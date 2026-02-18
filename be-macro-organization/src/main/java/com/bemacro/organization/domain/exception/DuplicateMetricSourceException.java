package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class DuplicateMetricSourceException extends OrganizationException {

    public DuplicateMetricSourceException(UUID providerId, UUID analysisId) {
        super(OrganizationErrorCode.DUPLICATE_METRIC_SOURCE,
              "Source already exists in provider " + providerId + " for analysis " + analysisId,
              providerId, analysisId);
        addMetadata("providerId", providerId);
        addMetadata("analysisId", analysisId);
    }
}
