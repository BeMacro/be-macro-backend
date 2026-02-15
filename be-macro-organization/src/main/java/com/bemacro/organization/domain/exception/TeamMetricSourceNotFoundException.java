package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class TeamMetricSourceNotFoundException extends RuntimeException {
    
    public TeamMetricSourceNotFoundException(UUID id) {
        super("TeamMetricSource not found with id: " + id);
    }
}
