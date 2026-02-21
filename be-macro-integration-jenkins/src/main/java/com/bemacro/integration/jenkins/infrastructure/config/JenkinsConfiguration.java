package com.bemacro.integration.jenkins.infrastructure.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for the Jenkins integration module.
 * Ensures Spring discovers all components within the Jenkins integration package.
 */
@Configuration
@ComponentScan(basePackages = "com.bemacro.integration.jenkins")
public class JenkinsConfiguration {
}
