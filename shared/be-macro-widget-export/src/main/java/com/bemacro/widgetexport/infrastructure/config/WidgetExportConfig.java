package com.bemacro.widgetexport.infrastructure.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
@EnableConfigurationProperties(WidgetExportProperties.class)
@ComponentScan(basePackages = "com.bemacro.widgetexport")
public class WidgetExportConfig {
}
