package com.bemacro.integration.datasource.model;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class TestConnectionResponse {
    boolean connected;
    String username;
    String message;
}
