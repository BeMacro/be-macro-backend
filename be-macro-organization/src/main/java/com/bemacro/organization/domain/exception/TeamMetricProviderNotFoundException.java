package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class TeamMetricProviderNotFoundException extends OrganizationException {

    public TeamMetricProviderNotFoundException(UUID id) {
        super(OrganizationErrorCode.TEAM_METRIC_PROVIDER_NOT_FOUND,
              "TeamMetricProvider not found with id: " + id, id);
        addMetadata("teamMetricProviderId", id);
    }
}
