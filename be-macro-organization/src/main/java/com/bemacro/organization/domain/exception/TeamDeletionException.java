package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class TeamDeletionException extends RuntimeException {
    
    public TeamDeletionException(UUID id, int childCount) {
        super("Cannot delete team " + id + ": " + childCount + " child teams exist");
    }
}
