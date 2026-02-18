package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class TeamDeletionException extends OrganizationException {

    public TeamDeletionException(UUID id, int childCount) {
        super(OrganizationErrorCode.TEAM_HAS_CHILDREN,
              "Cannot delete team " + id + ": " + childCount + " child teams exist",
              id, childCount);
        addMetadata("teamId", id);
        addMetadata("childCount", childCount);
    }
}
