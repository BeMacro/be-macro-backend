package com.bemacro.integration.specification.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = {"com.bemacro.integration.specification", "com.bemacro.integration.core"})
public class SpecificationIntegrationModuleConfig {
}
