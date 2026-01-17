package com.bemacro.integration.github.infrastructure.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for GitHub integration module.
 */
@Configuration
@ComponentScan(basePackages = {
        "com.bemacro.integration.github",
        "com.bemacro.integration.core"
})
public class GitHubConfig {
}
