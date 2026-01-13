package com.bemacro.integration.github.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableFeignClients(basePackages = "com.bemacro.integration.github.client")
public class GitHubConfig {
    // Basic configuration
}
