package com.bemacro.datasource.infrastructure.scheduler;

import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.application.service.DatasourceConnectionService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DatasourceConnectionScheduler {

    private final DatasourceRepository datasourceRepository;
    private final DatasourceConnectionService connectionService;

    /**
     * Intentionally NOT @Transactional at this level: connectionService.testConnection()
     * makes an HTTP call per datasource (each with its own @Transactional). Wrapping the
     * whole loop in one outer transaction would hold a single DB connection open for the
     * entire batch of network round-trips instead of one short transaction per datasource.
     */
    @Scheduled(fixedDelay = 3600000)
    public void scheduleConnectionTests() {
        log.info("Starting scheduled connection tests for active datasources");

        List<Datasource> activeDatasources = datasourceRepository.findAllByStatus(DatasourceStatus.ACTIVE);

        for (Datasource datasource : activeDatasources) {
            try {
                connectionService.testConnection(datasource.getId());
            } catch (RuntimeException e) {
                log.error("Failed to test connection for datasource: {}", datasource.getId(), e);
            }
        }

        log.info("Completed scheduled connection tests for {} datasources", activeDatasources.size());
    }
}
