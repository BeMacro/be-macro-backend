package com.bemacro.integration.scm.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = {"com.bemacro.integration.scm", "com.bemacro.integration.core"})
public class ScmModuleConfig {
}
