package com.bemacro.datasource.service;

import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.domain.entity.SyncJob;
import com.bemacro.datasource.event.DatasourceHistoryEvent;
import com.bemacro.datasource.mapper.DatasourceMapper;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import com.bemacro.datasource.registry.IntegrationAdapterRegistry;
import com.bemacro.datasource.repository.DatasourceRepository;
import com.bemacro.datasource.repository.SyncJobRepository;
import com.bemacro.domain.valueobject.Url;
import com.bemacro.integration.datasource.adapter.DatasourceIntegrationAdapter;
import com.bemacro.integration.datasource.adapter.SCMIntegrationAdapter;
import com.bemacro.integration.datasource.model.TestConnectionRequest;
import com.bemacro.integration.datasource.model.TestConnectionResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * DatasourceService - The "Brain" of the Datasource Module
 * 
 * This service orchestrates all datasource-related operations:
 * - CRUD operations for datasources
 * - Integration with SCM adapters (GitHub, GitLab, etc.)
 * - History tracking and event publishing
 * - Synchronization scheduling and execution
 * - Connection testing
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DatasourceService {

    private final DatasourceRepository datasourceRepository;
    private final SyncJobRepository syncJobRepository;
    private final DatasourceMapper datasourceMapper;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final IntegrationAdapterRegistry adapterRegistry;

    // ========== CRUD Operations ==========

    @Transactional
    public DatasourceResponse create(CreateDatasourceRequest request) {
        log.info("Creating datasource: {}", request.getName());

        try {
            // Map to entity
            Datasource datasource = datasourceMapper.toEntity(request);
            datasource.setUrl(Url.of(request.getUrl()));
            datasource.setStatus(DatasourceStatus.ACTIVE);

            // Serialize credentials
            String credentialsJson = objectMapper.writeValueAsString(request.getCredentials());
            datasource.setCredentialsJson(credentialsJson);

            // Set addon ID based on SCM type
            String addonId = request.getScmType().name().toLowerCase();
            datasource.setAddonId(addonId);

            // Save
            Datasource saved = datasourceRepository.save(datasource);
            log.info("Datasource created with id: {}", saved.getId());

            // Publish history event
            publishHistoryEvent(saved.getId(), HistoryEventType.DATASOURCE_CREATED,
                    HistoryStatus.SUCCESS, "Datasource created: " + saved.getName());

            return datasourceMapper.toResponse(saved);
        } catch (Exception e) {
            log.error("Failed to create datasource", e);
            throw new RuntimeException("Failed to create datasource: " + e.getMessage(), e);
        }
    }

    @Transactional(readOnly = true)
    public DatasourceResponse getById(UUID id) {
        Datasource datasource = datasourceRepository.findByIdAndEnabledTrue(id)
                .orElseThrow(() -> new IllegalArgumentException("Datasource not found: " + id));
        return datasourceMapper.toResponse(datasource);
    }

    @Transactional(readOnly = true)
    public List<DatasourceResponse> getAll() {
        return datasourceRepository.findAllByEnabledTrue().stream()
                .map(datasourceMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void delete(UUID id) {
        Datasource datasource = datasourceRepository.findByIdAndEnabledTrue(id)
                .orElseThrow(() -> new IllegalArgumentException("Datasource not found: " + id));

        datasource.softDelete("system", null);
        datasourceRepository.save(datasource);
        log.info("Datasource soft deleted: {}", id);

        publishHistoryEvent(datasource.getId(), HistoryEventType.DATASOURCE_DELETED,
                HistoryStatus.SUCCESS, "Datasource deleted: " + datasource.getName());
    }

    // ========== Integration Operations ==========

    @Transactional
    public TestConnectionResponse testConnection(UUID datasourceId) {
        log.info("Testing connection for datasource: {}", datasourceId);

        Datasource datasource = datasourceRepository.findByIdAndEnabledTrue(datasourceId)
                .orElseThrow(() -> new IllegalArgumentException("Datasource not found: " + datasourceId));

        try {
            // Get adapter
            DatasourceIntegrationAdapter adapter = adapterRegistry.getAdapter(datasource.getAddonId());

            // Deserialize credentials
            Map<String, String> credentials = objectMapper.readValue(
                    datasource.getCredentialsJson(),
                    new TypeReference<Map<String, String>>() {
                    });

            // Test connection
            TestConnectionRequest request = TestConnectionRequest.builder()
                    .url(datasource.getUrl().getValue())
                    .credentials(credentials)
                    .build();

            TestConnectionResponse response = adapter.testConnection(request);

            // Update status
            if (response.isConnected()) {
                datasource.setStatus(DatasourceStatus.ACTIVE);
                publishHistoryEvent(datasourceId, HistoryEventType.CONNECTION_TESTED,
                        HistoryStatus.SUCCESS, "Connection test successful");
            } else {
                datasource.setStatus(DatasourceStatus.ERROR);
                publishHistoryEvent(datasourceId, HistoryEventType.CONNECTION_TESTED,
                        HistoryStatus.FAILURE, "Connection test failed: " + response.getMessage());
            }

            datasourceRepository.save(datasource);
            return response;

        } catch (Exception e) {
            log.error("Connection test failed", e);
            datasource.setStatus(DatasourceStatus.ERROR);
            datasourceRepository.save(datasource);

            publishHistoryEvent(datasourceId, HistoryEventType.CONNECTION_TESTED,
                    HistoryStatus.FAILURE, "Connection test error: " + e.getMessage());

            throw new RuntimeException("Connection test failed: " + e.getMessage(), e);
        }
    }

    // ========== Sync Operations ==========

    @Async
    public void triggerSync(UUID datasourceId) {
        log.info("Triggering async sync for datasource: {}", datasourceId);
        syncDatasource(datasourceId);
    }

    @Transactional
    public void syncDatasource(UUID datasourceId) {
        log.info("Starting sync for datasource: {}", datasourceId);

        Datasource datasource = datasourceRepository.findByIdAndEnabledTrue(datasourceId)
                .orElseThrow(() -> new IllegalArgumentException("Datasource not found"));

        // Create sync job
        SyncJob job = new SyncJob();
        job.setDatasourceId(datasourceId);
        job.setStatus(HistoryStatus.IN_PROGRESS);
        job.setStartedAt(Instant.now());
        job = syncJobRepository.save(job);

        publishHistoryEvent(datasourceId, HistoryEventType.SYNC_STARTED,
                HistoryStatus.IN_PROGRESS, "Sync started");

        try {
            // Get adapter
            DatasourceIntegrationAdapter adapter = adapterRegistry.getAdapter(datasource.getAddonId());

            if (adapter instanceof SCMIntegrationAdapter scmAdapter) {
                // Deserialize credentials
                Map<String, String> credentials = objectMapper.readValue(
                        datasource.getCredentialsJson(),
                        new TypeReference<Map<String, String>>() {
                        });

                // Fetch data from SCM
                List<Map<String, Object>> repositories = scmAdapter.fetchRepositories(credentials);

                log.info("Fetched {} repositories for datasource {}", repositories.size(), datasourceId);

                // Update job
                job.setItemsProcessed(repositories.size());
                job.setStatus(HistoryStatus.SUCCESS);

                // Update datasource
                datasource.setLastSyncAt(Instant.now());
                datasource.setStatus(DatasourceStatus.ACTIVE);
                datasourceRepository.save(datasource);

                publishHistoryEvent(datasourceId, HistoryEventType.SYNC_COMPLETED,
                        HistoryStatus.SUCCESS, "Sync completed: " + repositories.size() + " items");

            } else {
                throw new UnsupportedOperationException("Adapter does not support synchronization");
            }

        } catch (Exception e) {
            log.error("Sync failed for datasource: {}", datasourceId, e);
            job.setStatus(HistoryStatus.FAILURE);
            job.setErrorMessage(e.getMessage());

            datasource.setStatus(DatasourceStatus.ERROR);
            datasourceRepository.save(datasource);

            publishHistoryEvent(datasourceId, HistoryEventType.SYNC_FAILED,
                    HistoryStatus.FAILURE, "Sync failed: " + e.getMessage());

        } finally {
            job.setCompletedAt(Instant.now());
            syncJobRepository.save(job);
        }
    }

    // ========== Helper Methods ==========

    private void publishHistoryEvent(UUID datasourceId, HistoryEventType eventType,
            HistoryStatus status, String message) {
        eventPublisher.publishEvent(DatasourceHistoryEvent.builder()
                .datasourceId(datasourceId)
                .eventType(eventType)
                .status(status)
                .message(message)
                .triggerUser("system") // TODO: Get from security context
                .build());
    }
}
