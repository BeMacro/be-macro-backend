package com.bemacro.integration.datasource.model;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.util.Map;

@Value
@Builder
@Jacksonized
public class TestConnectionRequest {
    String addonId; // e.g. "github"
    String url; // e.g. "https://api.github.com"
    Map<String, String> credentials;
}
