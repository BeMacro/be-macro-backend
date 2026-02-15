package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class TeamMetricProviderNotFoundException extends RuntimeException {
    
    public TeamMetricProviderNotFoundException(UUID id) {
        super("TeamMetricProvider not found with id: " + id);
    }
}
