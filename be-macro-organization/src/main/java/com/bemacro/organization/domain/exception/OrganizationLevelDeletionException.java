package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class OrganizationLevelDeletionException extends RuntimeException {
    
    public OrganizationLevelDeletionException(UUID levelId, int teamCount) {
        super("Cannot delete organization level " + levelId + ": " + teamCount + " teams use this level");
    }
}
