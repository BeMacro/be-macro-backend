package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class OrganizationDeletionException extends RuntimeException {
    
    public OrganizationDeletionException(UUID id, int teamCount) {
        super("Cannot delete organization " + id + ": " + teamCount + " teams exist");
    }
}
