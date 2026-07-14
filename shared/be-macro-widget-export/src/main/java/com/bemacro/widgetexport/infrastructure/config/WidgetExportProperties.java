package com.bemacro.widgetexport.infrastructure.config;

import com.bemacro.widgetexport.application.port.output.ExportConfigurationPort;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "bemacro.widget-export")
public class WidgetExportProperties implements ExportConfigurationPort {

    /** Maximum exports per user before FIFO cleanup (unpinned only). */
    private int maxExportsPerUser = 20;

    /** Row count threshold for async processing. Exports above this use @Async. */
    private long asyncThreshold = 5000;

    /** Maximum rows allowed in a single export. */
    private long maxRows = 100000;

    /** Days after which failed exports are cleaned up. */
    private int failedExportRetentionDays = 7;
}
