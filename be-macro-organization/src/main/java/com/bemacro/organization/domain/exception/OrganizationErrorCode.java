package com.bemacro.organization.domain.exception;

import com.bemacro.exception.ErrorCodeProvider;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OrganizationErrorCode implements ErrorCodeProvider {

    // Not Found (404)
    ORGANIZATION_NOT_FOUND("organization.error.organizationNotFound", 404),
    TEAM_NOT_FOUND("organization.error.teamNotFound", 404),
    USER_NOT_FOUND("organization.error.userNotFound", 404),
    TEAM_METRIC_PROVIDER_NOT_FOUND("organization.error.teamMetricProviderNotFound", 404),
    TEAM_METRIC_SOURCE_NOT_FOUND("organization.error.teamMetricSourceNotFound", 404),
    MEMBERSHIP_NOT_FOUND("organization.error.membershipNotFound", 404),

    // Conflict (409)
    USER_ALREADY_EXISTS("organization.error.userAlreadyExists", 409),
    IDENTITY_ALREADY_EXISTS("organization.error.identityAlreadyExists", 409),
    DUPLICATE_METRIC_SOURCE("organization.error.duplicateMetricSource", 409),
    MEMBER_ALREADY_EXISTS("organization.error.memberAlreadyExists", 409),

    // Deletion Constraint (409)
    ORGANIZATION_HAS_TEAMS("organization.error.organizationHasTeams", 409),
    TEAM_HAS_CHILDREN("organization.error.teamHasChildren", 409),
    LEVEL_IN_USE("organization.error.levelInUse", 409),

    // Internal Server Error (500)
    KEYCLOAK_PROVISIONING_FAILED("organization.error.keycloakProvisioningFailed", 500);

    private final String messageKey;
    private final int httpStatus;
}
