package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class OrganizationDeletionException extends OrganizationException {

    public OrganizationDeletionException(UUID id, int teamCount) {
        super(OrganizationErrorCode.ORGANIZATION_HAS_TEAMS,
              "Cannot delete organization " + id + ": " + teamCount + " teams exist",
              id, teamCount);
        addMetadata("organizationId", id);
        addMetadata("teamCount", teamCount);
    }
}
