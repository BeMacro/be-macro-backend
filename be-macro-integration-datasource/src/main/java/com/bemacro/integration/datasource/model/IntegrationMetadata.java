package com.bemacro.integration.datasource.model;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class IntegrationMetadata {
    String name; // e.g. "GitHub"
    String type; // e.g. "SCM"
    List<String> requiredCredentials; // e.g. ["token"]
    List<String> supportedFeatures; // e.g. ["REPOSITORIES", "COMMITS"]
    boolean supportsCloudAndSelfHosted;
}
