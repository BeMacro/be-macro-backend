package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class TeamMetricSourceNotFoundException extends OrganizationException {

    public TeamMetricSourceNotFoundException(UUID id) {
        super(OrganizationErrorCode.TEAM_METRIC_SOURCE_NOT_FOUND,
              "TeamMetricSource not found with id: " + id, id);
        addMetadata("teamMetricSourceId", id);
    }
}
