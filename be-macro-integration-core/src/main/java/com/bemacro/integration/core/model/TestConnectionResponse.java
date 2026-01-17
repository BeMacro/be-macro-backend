package com.bemacro.integration.core.model;

import lombok.Builder;
import lombok.Value;

/**
 * Response from testing integration connection.
 */
@Value
@Builder
public class TestConnectionResponse {
    boolean connected;
    String username;
    String message;
}
