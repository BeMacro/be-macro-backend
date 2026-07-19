package com.bemacro.organization.presentation.annotation;

import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.bemacro.organization.application.port.output.AuditLogWriter;
import com.bemacro.organization.domain.entity.AuditLog;
import com.bemacro.organization.domain.enums.AuditOutcome;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Optional;
import java.util.UUID;

/**
 * Writes an audit_log row for any @Audited method that reaches this aspect — since it runs
 * inside AuthorizationAspect (@Order(0), outer), a permission-denied call never proceeds this
 * far, so only calls that pass the capability check and actually run are recorded.
 */
@Slf4j
@Aspect
@Component
@Order(10)
@RequiredArgsConstructor
public class AuditAspect {

    private static final String REASON_HEADER = "X-Audit-Reason";

    private final CurrentUserProvider currentUserProvider;
    private final AuditLogWriter auditLogWriter;

    @Around("@annotation(audited)")
    public Object recordAudit(ProceedingJoinPoint joinPoint, Audited audited) throws Throwable {
        Optional<CurrentUser> currentUserOpt = currentUserProvider.getCurrentUser();
        if (currentUserOpt.isEmpty()) {
            return joinPoint.proceed();
        }
        CurrentUser currentUser = currentUserOpt.get();

        Object[] args = joinPoint.getArgs();
        UUID pathVariableTargetId = extractPathVariableId(joinPoint, args);
        UUID organizationIdFromArgs = "ORGANIZATION".equals(audited.targetType())
                ? null
                : extractFirstMatch(args, "getOrganizationId", "organizationId");

        try {
            Object proceedResult = joinPoint.proceed();
            UUID targetId = pathVariableTargetId != null ? pathVariableTargetId : extractResultId(proceedResult);
            UUID organizationId = resolveOrganizationId(audited, targetId, organizationIdFromArgs, proceedResult);
            write(audited, currentUser, targetId, organizationId, AuditOutcome.SUCCESS, null);
            return proceedResult;
        } catch (Throwable t) {
            UUID organizationId = resolveOrganizationId(audited, pathVariableTargetId, organizationIdFromArgs, null);
            write(audited, currentUser, pathVariableTargetId, organizationId, AuditOutcome.FAILURE, t.getMessage());
            throw t;
        }
    }

    /** The org an operation belongs to is the RESOURCE's own org, not the caller's — never the actor's active org. */
    private UUID resolveOrganizationId(Audited audited, UUID targetId, UUID organizationIdFromArgs, Object result) {
        if ("ORGANIZATION".equals(audited.targetType())) {
            return targetId;
        }
        if (organizationIdFromArgs != null) {
            return organizationIdFromArgs;
        }
        if (result == null) {
            return null;
        }
        Object body = unwrapBody(result);
        return extractFirstMatch(new Object[]{body}, "getOrganizationId", "organizationId");
    }

    private void write(Audited audited, CurrentUser currentUser, UUID targetId, UUID organizationId, AuditOutcome outcome, String errorMessage) {
        try {
            AuditLog entry = new AuditLog();
            entry.setActorId(currentUser.getId());
            entry.setActorEmail(currentUser.getEmail());
            entry.setActorDisplayName(currentUser.getDisplayName());
            entry.setAction(audited.action());
            entry.setTargetType(audited.targetType());
            entry.setTargetId(targetId);
            entry.setReason(extractReasonHeader());
            entry.setOutcome(outcome);
            entry.setErrorMessage(errorMessage);
            entry.setOrganizationId(organizationId);
            auditLogWriter.write(entry);
        } catch (RuntimeException e) {
            log.warn("Failed to write audit log entry for action={}", audited.action(), e);
        }
    }

    private String extractReasonHeader() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        return attributes.getRequest().getHeader(REASON_HEADER);
    }

    private UUID extractPathVariableId(ProceedingJoinPoint joinPoint, Object[] args) {
        Method method = ((org.aspectj.lang.reflect.MethodSignature) joinPoint.getSignature()).getMethod();
        Parameter[] parameters = method.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            if (parameters[i].isAnnotationPresent(PathVariable.class) && args[i] instanceof UUID uuid) {
                return uuid;
            }
        }
        return null;
    }

    private UUID extractResultId(Object result) {
        Object target = unwrapBody(result);
        UUID id = extractFirstMatch(new Object[]{target}, "getId", "id");
        return id;
    }

    /** Unwraps ResponseEntity<ApiResponse<T>>/ApiResponse<T> down to the raw response DTO. */
    private Object unwrapBody(Object result) {
        Object body = result instanceof ResponseEntity<?> responseEntity ? responseEntity.getBody() : result;
        Object responseData = tryInvoke(body, "getData");
        return responseData != null ? responseData : body;
    }

    /** Best-effort reflection: tries each candidate accessor name on each object, returns the first UUID found. */
    private UUID extractFirstMatch(Object[] candidates, String... accessorNames) {
        for (Object candidate : candidates) {
            for (String accessorName : accessorNames) {
                Object value = tryInvoke(candidate, accessorName);
                if (value instanceof UUID uuid) {
                    return uuid;
                }
            }
        }
        return null;
    }

    private Object tryInvoke(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
