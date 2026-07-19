package com.bemacro.organization.presentation.annotation;

import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.bemacro.organization.application.port.output.AuditLogWriter;
import com.bemacro.organization.domain.entity.AuditLog;
import com.bemacro.organization.domain.enums.AuditOutcome;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.bind.annotation.PathVariable;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditAspectTest {

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private AuditLogWriter auditLogWriter;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private MethodSignature methodSignature;

    @Mock
    private CurrentUser currentUser;

    private AuditAspect auditAspect;

    private final Audited auditedCreate = annotationOf("update", UUID.class, String.class);

    @BeforeEach
    void setUp() {
        auditAspect = new AuditAspect(currentUserProvider, auditLogWriter);
        lenient().when(joinPoint.getSignature()).thenReturn(methodSignature);
    }

    private void givenAuthenticatedActor() {
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(currentUser));
        when(currentUser.getId()).thenReturn(UUID.randomUUID());
        when(currentUser.getEmail()).thenReturn("actor@example.com");
        when(currentUser.getDisplayName()).thenReturn("Actor Name");
    }

    @Nested
    @DisplayName("Target id extraction from @PathVariable")
    class PathVariableExtraction {

        @Test
        @DisplayName("Should extract the UUID @PathVariable argument as targetId")
        void pathVariableUuidArg_shouldBeUsedAsTargetId() throws Throwable {
            // Given
            givenAuthenticatedActor();
            UUID targetId = UUID.randomUUID();
            Method method = sampleMethod("update", UUID.class, String.class);
            when(methodSignature.getMethod()).thenReturn(method);
            when(joinPoint.getArgs()).thenReturn(new Object[]{targetId, "new-name"});
            when(joinPoint.proceed()).thenReturn("ok");

            // When
            auditAspect.recordAudit(joinPoint, auditedCreate);

            // Then
            var captor = org.mockito.ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogWriter).write(captor.capture());
            assertThat(captor.getValue().getTargetId()).isEqualTo(targetId);
            assertThat(captor.getValue().getOutcome()).isEqualTo(AuditOutcome.SUCCESS);
        }

        @Test
        @DisplayName("No @PathVariable UUID present should leave targetId null when result has none either")
        void noPathVariable_shouldFallBackToNull() throws Throwable {
            // Given
            givenAuthenticatedActor();
            Method method = sampleMethod("noPathVariable", String.class);
            when(methodSignature.getMethod()).thenReturn(method);
            when(joinPoint.getArgs()).thenReturn(new Object[]{"value"});
            when(joinPoint.proceed()).thenReturn("plain result with no id");

            // When
            auditAspect.recordAudit(joinPoint, auditedCreate);

            // Then
            var captor = org.mockito.ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogWriter).write(captor.capture());
            assertThat(captor.getValue().getTargetId()).isNull();
        }
    }

    @Nested
    @DisplayName("Success and failure outcomes")
    class OutcomeHandling {

        @Test
        @DisplayName("Successful method execution should write a SUCCESS audit entry and return the result untouched")
        void successfulExecution_shouldWriteSuccessEntry() throws Throwable {
            // Given
            givenAuthenticatedActor();
            Method method = sampleMethod("noPathVariable", String.class);
            when(methodSignature.getMethod()).thenReturn(method);
            when(joinPoint.getArgs()).thenReturn(new Object[]{"value"});
            when(joinPoint.proceed()).thenReturn("the-result");

            // When
            Object result = auditAspect.recordAudit(joinPoint, auditedCreate);

            // Then
            assertThat(result).isEqualTo("the-result");
            var captor = org.mockito.ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogWriter).write(captor.capture());
            assertThat(captor.getValue().getOutcome()).isEqualTo(AuditOutcome.SUCCESS);
            assertThat(captor.getValue().getErrorMessage()).isNull();
        }

        @Test
        @DisplayName("A thrown exception should write a FAILURE audit entry with the error message, then rethrow")
        void failedExecution_shouldWriteFailureEntryAndRethrow() throws Throwable {
            // Given
            givenAuthenticatedActor();
            Method method = sampleMethod("update", UUID.class, String.class);
            when(methodSignature.getMethod()).thenReturn(method);
            UUID targetId = UUID.randomUUID();
            when(joinPoint.getArgs()).thenReturn(new Object[]{targetId, "new-name"});
            when(joinPoint.proceed()).thenThrow(new IllegalStateException("duplicate name"));

            // When / Then
            assertThrows(IllegalStateException.class, () -> auditAspect.recordAudit(joinPoint, auditedCreate));

            var captor = org.mockito.ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogWriter).write(captor.capture());
            assertThat(captor.getValue().getOutcome()).isEqualTo(AuditOutcome.FAILURE);
            assertThat(captor.getValue().getErrorMessage()).isEqualTo("duplicate name");
            assertThat(captor.getValue().getTargetId()).isEqualTo(targetId);
        }
    }

    @Test
    @DisplayName("No authenticated current user should proceed without writing an audit entry")
    void noCurrentUser_shouldSkipAuditWrite() throws Throwable {
        // Given
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.empty());
        when(joinPoint.proceed()).thenReturn("ok");

        // When
        Object result = auditAspect.recordAudit(joinPoint, auditedCreate);

        // Then
        assertThat(result).isEqualTo("ok");
        verify(auditLogWriter, never()).write(any());
    }

    private static Method sampleMethod(String name, Class<?>... paramTypes) {
        try {
            return SampleController.class.getMethod(name, paramTypes);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Audited annotationOf(String name, Class<?>... paramTypes) {
        return sampleMethod(name, paramTypes).getAnnotation(Audited.class);
    }

    static class SampleController {

        @Audited(action = "SAMPLE_UPDATE", targetType = "SAMPLE")
        public String update(@PathVariable UUID id, String name) {
            return "updated";
        }

        @Audited(action = "SAMPLE_UPDATE", targetType = "SAMPLE")
        public String noPathVariable(String value) {
            return "no id here";
        }
    }
}
