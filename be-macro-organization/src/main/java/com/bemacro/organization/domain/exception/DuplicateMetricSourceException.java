package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class DuplicateMetricSourceException extends RuntimeException {
    
    public DuplicateMetricSourceException(UUID providerId, UUID analysisId) {
        super("Source already exists in provider " + providerId + " for analysis " + analysisId);
    }
}
