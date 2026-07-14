package com.bemacro.http.client;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * HTTP client configuration for all SCM/CI-CD integrations.
 *
 * @author Ömer Karabaş
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "integration.http")
public class IntegrationHttpClientConfiguration {

    /**
     * Connect timeout in milliseconds.
     * Default: 10000 ms (10 seconds)
     */
    private int connectTimeoutMillis = 10_000;

    /**
     * Read timeout in milliseconds.
     * Default: 30000 ms (30 seconds)
     */
    private int readTimeoutMillis = 30_000;
}