package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class TeamNotFoundException extends OrganizationException {

    public TeamNotFoundException(UUID id) {
        super(OrganizationErrorCode.TEAM_NOT_FOUND,
              "Team not found with id: " + id, id);
        addMetadata("teamId", id);
    }
}
