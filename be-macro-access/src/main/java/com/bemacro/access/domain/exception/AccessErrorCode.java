package com.bemacro.access.domain.exception;

import com.bemacro.exception.ErrorCodeProvider;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AccessErrorCode implements ErrorCodeProvider {

    ROLE_NOT_FOUND("access.error.roleNotFound", 404),
    CAPABILITY_NOT_FOUND("access.error.capabilityNotFound", 404),
    ROLE_ASSIGNMENT_NOT_FOUND("access.error.roleAssignmentNotFound", 404),
    POLICY_SET_NOT_FOUND("access.error.policySetNotFound", 404),
    RULE_NOT_FOUND("access.error.ruleNotFound", 404),
    SYSTEM_ROLE_PROTECTED("access.error.systemRoleProtected", 400),
    DUPLICATE_ROLE_NAME("access.error.duplicateRoleName", 409),
    DUPLICATE_ASSIGNMENT("access.error.duplicateAssignment", 409),
    RULE_VALIDATION_FAILED("access.error.ruleValidationFailed", 400),
    RULE_PUBLISH_FAILED("access.error.rulePublishFailed", 400),
    LAST_SYSTEM_ADMIN("access.error.lastSystemAdmin", 400);

    private final String messageKey;
    private final int httpStatus;
}
