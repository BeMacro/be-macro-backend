package com.bemacro.integration.core.presentation.model;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.util.Map;

/**
 * Request for testing integration connection.
 */
@Value
@Builder
@Jacksonized
public class TestConnectionRequest {
    String addonId;
    String url;
    Map<String, String> credentials;
}
