package com.bemacro.integration.cicd.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = {"com.bemacro.integration.cicd", "com.bemacro.integration.core"})
public class CicdModuleConfig {
}
