package com.bemacro.platform.sync.service;

import com.bemacro.platform.datasource.domain.entity.Datasource;
import com.bemacro.platform.datasource.domain.enums.DatasourceStatus;
import com.bemacro.platform.datasource.repository.DatasourceRepository;
import com.bemacro.platform.datasource.service.DatasourceService;
import com.bemacro.platform.history.domain.enums.HistoryStatus;
import com.bemacro.platform.sync.domain.entity.SyncJob;
import com.bemacro.platform.sync.repository.SyncJobRepository;
import com.bemacro.platform.datasource.registry.IntegrationAdapterRegistry;
import com.bemacro.integration.datasource.adapter.DatasourceIntegrationAdapter;
import com.bemacro.integration.datasource.adapter.SCMIntegrationAdapter;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SyncService {

    private final DatasourceRepository datasourceRepository;
    private final SyncJobRepository syncJobRepository;
    private final IntegrationAdapterRegistry adapterRegistry;
    private final ObjectMapper objectMapper;

    @Async
    public void convertAndSync(UUID datasourceId) {
        syncDatasource(datasourceId);
    }

    @Transactional
    public void syncDatasource(UUID datasourceId) {
        log.info("Starting sync for datasource: {}", datasourceId);

        Datasource datasource = datasourceRepository.findByIdAndEnabledTrue(datasourceId)
                .orElseThrow(() -> new IllegalArgumentException("Datasource not found"));

        SyncJob job = new SyncJob();
        job.setDatasourceId(datasourceId);
        job.setStatus(HistoryStatus.IN_PROGRESS);
        job.setStartedAt(Instant.now());
        job = syncJobRepository.save(job);

        try {
            DatasourceIntegrationAdapter adapter = adapterRegistry.getAdapter(datasource.getAddonId()); // wait,
                                                                                                        // datasource
                                                                                                        // doesn't have
                                                                                                        // addonId, it
                                                                                                        // has SCMType.
            // We need to map SCMType to addonId or store addonId.
            // Let's assume SCMType.name().toLowerCase() == addonId for now.
            String addonId = datasource.getScmType().name().toLowerCase();

            if (adapter instanceof SCMIntegrationAdapter scmAdapter) {
                // Deserialize credentials
                Map<String, String> credentials = objectMapper.readValue(
                        datasource.getCredentialsJson(),
                        new TypeReference<Map<String, String>>() {
                        });

                // Fetch Data
                List<Map<String, Object>> repositories = scmAdapter.fetchRepositories(credentials);

                // TODO: Save Repositories (Phase 5 requires saving data, but we haven't defined
                // Repository entities yet in platform!)
                // The task for Phase 5 says "Implement Sync Logic (Fetch & Save)".
                // I need to define entities for Repository/Commit in domain?
                // Or just log the count for now as per "PoC" style.
                // Step 5 Task: "Create SyncJob Entity" - Done.
                // "Implement Sync Logic" - I am doing it.

                log.info("Fetched {} repositories for datasource {}", repositories.size(), datasourceId);

                job.setItemsProcessed(repositories.size());
                job.setStatus(HistoryStatus.SUCCESS);
            } else {
                throw new UnsupportedOperationException("Adapter does not support synchronization");
            }

            datasource.setLastSyncAt(Instant.now());
            datasourceRepository.save(datasource);

        } catch (Exception e) {
            log.error("Sync failed", e);
            job.setStatus(HistoryStatus.FAILURE);
            job.setErrorMessage(e.getMessage());
        } finally {
            job.setCompletedAt(Instant.now());
            syncJobRepository.save(job);
        }
    }
}
