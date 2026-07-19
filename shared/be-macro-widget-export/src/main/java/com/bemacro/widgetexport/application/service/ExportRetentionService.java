package com.bemacro.widgetexport.application.service;

import com.bemacro.widgetexport.application.port.input.ExportPersistencePort;
import com.bemacro.widgetexport.application.port.output.ExportConfigurationPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExportRetentionService {

    private final ExportConfigurationPort properties;

    public void enforceRetention(ExportPersistencePort port, String createdBy) {
        long unpinnedCount = port.countUnpinnedByUser(createdBy);
        int maxPerUser = properties.getMaxExportsPerUser();

        if (unpinnedCount <= maxPerUser) {
            return;
        }

        int excess = (int) (unpinnedCount - maxPerUser);
        List<UUID> toDelete = port.findOldestUnpinnedByUser(createdBy, excess);

        for (UUID jobId : toDelete) {
            try {
                port.deleteJob(jobId);
                log.debug("Retention cleanup: deleted export job {} for user {}", jobId, createdBy);
            } catch (RuntimeException e) {
                log.warn("Failed to delete export job {} during retention cleanup", jobId, e);
            }
        }

        if (!toDelete.isEmpty()) {
            log.info("Retention cleanup: deleted {} old exports for user {} (namespace={})",
                    toDelete.size(), createdBy, port.getNamespace());
        }
    }
}
