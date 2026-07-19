package com.bemacro.widgetexport.infrastructure.scheduler;

import com.bemacro.widgetexport.application.port.input.ExportPersistencePort;
import com.bemacro.widgetexport.infrastructure.config.WidgetExportProperties;
import com.bemacro.widgetexport.infrastructure.registry.ExportPersistenceRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExportCleanupSchedulerProvider {

    private final ExportPersistenceRegistry persistenceRegistry;
    private final WidgetExportProperties properties;

    @Scheduled(cron = "0 0 3 * * *") // Run daily at 3 AM
    public void cleanupFailedExports() {
        Instant failedThreshold = Instant.now()
                .minus(properties.getFailedExportRetentionDays(), ChronoUnit.DAYS);

        int totalCleaned = 0;

        for (ExportPersistencePort port : persistenceRegistry.getAllPorts()) {
            try {
                List<UUID> candidates = port.findCleanupCandidates(failedThreshold);
                for (UUID jobId : candidates) {
                    try {
                        port.deleteJob(jobId);
                        totalCleaned++;
                    } catch (RuntimeException e) {
                        log.warn("Failed to cleanup export job: {}", jobId, e);
                    }
                }
            } catch (RuntimeException e) {
                log.error("Export cleanup failed for namespace: {}", port.getNamespace(), e);
            }
        }

        if (totalCleaned > 0) {
            log.info("Export cleanup completed: {} failed/stale exports removed", totalCleaned);
        }
    }
}
