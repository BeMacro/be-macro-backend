package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class OrganizationLevelDeletionException extends OrganizationException {

    public OrganizationLevelDeletionException(UUID levelId, int teamCount) {
        super(OrganizationErrorCode.LEVEL_IN_USE,
              "Cannot delete organization level " + levelId + ": " + teamCount + " teams use this level",
              levelId, teamCount);
        addMetadata("levelId", levelId);
        addMetadata("teamCount", teamCount);
    }
}
