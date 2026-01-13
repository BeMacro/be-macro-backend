package com.bemacro.datasource.service;

import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.event.DatasourceHistoryEvent;
import com.bemacro.datasource.mapper.DatasourceMapper;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import com.bemacro.datasource.registry.IntegrationAdapterRegistry;
import com.bemacro.datasource.repository.DatasourceRepository;
import com.bemacro.domain.valueobject.Url;
import com.bemacro.exception.base.BusinessException;
import com.bemacro.exception.model.ErrorCode;
import com.bemacro.integration.datasource.adapter.DatasourceIntegrationAdapter;
import com.bemacro.integration.datasource.model.TestConnectionRequest;
import com.bemacro.integration.datasource.model.TestConnectionResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DatasourceService {

    private final DatasourceRepository datasourceRepository;
    private final DatasourceMapper datasourceMapper;
    private final IntegrationAdapterRegistry adapterRegistry;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    // ========================
    // CRUD Operations
    // ========================

    @Transactional
    public DatasourceResponse create(CreateDatasourceRequest request) {
        log.info("Creating datasource: {}", request.getName());

        try {
            Datasource datasource = datasourceMapper.toEntity(request);
            datasource.setUrl(Url.of(request.getUrl()));
            datasource.setStatus(DatasourceStatus.ACTIVE);
            datasource.setAddonId(request.getScmType().name().toLowerCase());

            String credentialsJson = objectMapper.writeValueAsString(request.getCredentials());
            datasource.setCredentialsJson(credentialsJson);

            Datasource saved = datasourceRepository.save(datasource);

            publishHistoryEvent(
                    saved.getId(),
                    HistoryEventType.DATASOURCE_CREATED,
                    HistoryStatus.SUCCESS,
                    "Datasource created: " + saved.getName(),
                    null,
                    null);

            log.info("Created datasource with ID: {}", saved.getId());
            return datasourceMapper.toResponse(saved);

        } catch (JsonProcessingException e) {
            log.error("Failed to serialize credentials", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to process credentials");
        }
    }

    @Transactional(readOnly = true)
    public DatasourceResponse getById(UUID id) {
        Datasource datasource = findById(id);
        return datasourceMapper.toResponse(datasource);
    }

    @Transactional(readOnly = true)
    public List<DatasourceResponse> getAll() {
        return datasourceRepository.findAll().stream()
                .map(datasourceMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void delete(UUID id) {
        log.info("Deleting datasource: {}", id);
        Datasource datasource = findById(id);

        datasource.setStatus(DatasourceStatus.INACTIVE);
        datasourceRepository.save(datasource);

        publishHistoryEvent(
                id,
                HistoryEventType.DATASOURCE_DELETED,
                HistoryStatus.SUCCESS,
                "Datasource deleted: " + datasource.getName(),
                null,
                null);

        log.info("Deleted datasource: {}", id);
    }

    // ========================
    // Connection Testing
    // ========================

    @Transactional
    public TestConnectionResponse testConnection(UUID datasourceId) {
        log.info("Testing connection for datasource: {}", datasourceId);

        Datasource datasource = findById(datasourceId);
        DatasourceIntegrationAdapter adapter = adapterRegistry.getAdapter(datasource.getAddonId());

        long startTime = System.currentTimeMillis();

        Map<String, String> credentials = parseCredentials(datasource.getCredentialsJson());

        TestConnectionRequest request = TestConnectionRequest.builder()
                .addonId(datasource.getAddonId())
                .url(datasource.getUrl().getValue())
                .credentials(credentials)
                .build();

        TestConnectionResponse response = adapter.testConnection(request);
        long duration = System.currentTimeMillis() - startTime;

        HistoryStatus status = response.isConnected() ? HistoryStatus.SUCCESS : HistoryStatus.FAILURE;
        String endpoint = "/api/test-connection";

        publishHistoryEvent(
                datasourceId,
                HistoryEventType.CONNECTION_TESTED,
                status,
                response.getMessage(),
                endpoint,
                duration);

        if (response.isConnected()) {
            datasource.setLastSyncAt(Instant.now());
            datasourceRepository.save(datasource);
            log.info("Connection test successful for datasource: {}", datasourceId);
        } else {
            log.warn("Connection test failed for datasource: {}", datasourceId);
        }

        return response;
    }

    // ========================
    // Helper Methods
    // ========================

    private Datasource findById(UUID id) {
        return datasourceRepository.findById(id)
                .orElseThrow(
                        () -> new BusinessException(ErrorCode.DATASOURCE_NOT_FOUND, "Datasource not found: " + id));
    }

    private Map<String, String> parseCredentials(String credentialsJson) {
        try {
            return objectMapper.readValue(credentialsJson, new TypeReference<Map<String, String>>() {
            });
        } catch (JsonProcessingException e) {
            log.error("Failed to parse credentials JSON", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to parse credentials");
        }
    }

    private void publishHistoryEvent(UUID datasourceId, HistoryEventType eventType, HistoryStatus status,
            String message, String endpoint, Long durationMs) {
        DatasourceHistoryEvent event = DatasourceHistoryEvent.builder()
                .datasourceId(datasourceId)
                .eventType(eventType)
                .status(status)
                .message(message)
                .endpoint(endpoint)
                .durationMs(durationMs)
                .triggerUser("system")
                .build();

        eventPublisher.publishEvent(event);
    }
}
