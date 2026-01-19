package com.bemacro.datasource.application.service;

import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.domain.entity.DatasourceDeletionAudit;
import com.bemacro.datasource.presentation.mapper.DatasourceMapper;
import com.bemacro.datasource.model.dto.request.UpdateDatasourceRequest;
import com.bemacro.datasource.domain.entity.DatasourceRelation;
import com.bemacro.datasource.application.port.output.DatasourceRelationRepository;
import com.bemacro.datasource.application.port.output.DatasourceDeletionAuditRepository;
import com.bemacro.datasource.infrastructure.adapter.persistence.repository.DatasourceHistoryJpaRepository;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.infrastructure.adapter.integration.IntegrationAdapterRegistry;
import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.domain.valueobject.Url;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.datasource.domain.exception.DatasourceException;
import com.bemacro.datasource.domain.exception.DatasourceErrorCode;
import com.bemacro.datasource.domain.exception.DatasourceInUseException;
import com.bemacro.datasource.domain.exception.DatasourceNotFoundException;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.messaging.event.HistoryEventType;
import com.bemacro.messaging.event.HistoryStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class DatasourceService {

    private final DatasourceRepository datasourceRepository;
    private final DatasourceRelationRepository relationRepository;
    private final DatasourceMapper datasourceMapper;
    private final IntegrationAdapterRegistry adapterRegistry;
    private final ObjectMapper objectMapper;
    private final DatasourceHistoryService historyService;
    private final DatasourceDeletionAuditRepository auditRepository;
    private final DatasourceHistoryJpaRepository historyJpaRepository;
    
    @Value("${bemacro.datasource.inactive-threshold:5}")
    private int inactiveThreshold;

    @Transactional
    public DatasourceResponse create(CreateDatasourceRequest request) {
        log.info("Creating datasource: {}", request.getName());

        if (datasourceRepository.existsByName(request.getName())) {
            throw new DatasourceException(DatasourceErrorCode.DATASOURCE_NAME_CONFLICT,
                    "Datasource name conflict", request.getName());
        }

        // Validate credentials using SCMType schema
        List<String> missingFields = request.getScmType().validateCredentials(request.getCredentials());
        if (!missingFields.isEmpty()) {
            throw new DatasourceException(DatasourceErrorCode.DATASOURCE_VALIDATION_ERROR,
                    "Missing required credential fields: " + String.join(", ", missingFields));
        }

        Datasource datasource = datasourceMapper.toEntity(request);
        if (request.getUrl() != null && !request.getUrl().isBlank()) {
            datasource.setUrl(Url.of(request.getUrl()));
        }
        datasource.setStatus(DatasourceStatus.ACTIVE);
        datasource.setAddonId(request.getScmType().name().toLowerCase());

        try {
            String credentialsJson = objectMapper.writeValueAsString(request.getCredentials());
            datasource.setCredentialsJson(credentialsJson);

            Datasource saved = datasourceRepository.save(datasource);

            log.info("Created datasource with ID: {}", saved.getId());
            return datasourceMapper.toResponse(saved);

        } catch (JsonProcessingException e) {
            log.error("Failed to serialize credentials", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Credential processing failed", e);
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
    public DatasourceResponse update(UUID id, UpdateDatasourceRequest request) {
        log.info("Updating datasource: {}", id);

        Datasource datasource = findById(id);

        boolean credentialsUpdated = request.getCredentials() != null && !request.getCredentials().isEmpty();

        datasource.setName(request.getName());
        datasource.setDescription(request.getDescription());

        if (request.getUrl() != null && !request.getUrl().isBlank()) {
            datasource.setUrl(Url.of(request.getUrl()));
        } else {
            datasource.setUrl(null);
        }

        // Update credentials if provided
        if (credentialsUpdated) {
            try {
                // Validate that token has changed
                validateTokenChanged(datasource, request.getCredentials());
                
                String credentialsJson = objectMapper.writeValueAsString(request.getCredentials());
                datasource.setCredentialsJson(credentialsJson);
            } catch (JsonProcessingException e) {
                log.error("Failed to serialize credentials", e);
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Credential processing failed", e);
            }
        }

        Datasource saved = datasourceRepository.save(datasource);
        log.info("Updated datasource: {}", id);

        return datasourceMapper.toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        log.info("Deleting datasource: {}", id);
        Datasource datasource = findById(id);

        // Check for dependent relations
        List<DatasourceRelation> relations = relationRepository.findAllByDatasourceId(id);
        // If there are related analyses, block deletion
        if (!relations.isEmpty()) {
            List<String> dependentItemNames = relations.stream()
                    .map(DatasourceRelation::getRelatedEntityType)
                    .distinct()
                    .collect(Collectors.toList());

            throw new DatasourceInUseException(dependentItemNames);
        }

        // 1. Create audit log before deletion (for tracking who deleted what and when)
        DatasourceDeletionAudit audit = DatasourceDeletionAudit.builder()
                .deletedDatasourceId(id)
                .deletedDatasourceName(datasource.getName())
                .scmType(datasource.getScmType() != null ? datasource.getScmType().name() : null)
                .deletedBy("system") // TODO: Get from SecurityContext
                .deletedByUserId(null) // TODO: Get from SecurityContext
                .deletionReason("User requested deletion")
                .build();
        auditRepository.save(audit);

        // 2. Delete activity history logs
        historyJpaRepository.deleteByDatasourceId(id);

        // 3. Delete the datasource itself (hard delete)
        datasourceRepository.delete(datasource);

        log.info("Deleted datasource: {} with all related history logs", id);
    }

    @Transactional
    public TestConnectionResponse testConnection(UUID datasourceId) {
        log.info("Testing connection for datasource: {}", datasourceId);

        Datasource datasource = findById(datasourceId);
        IntegrationAdapter adapter = adapterRegistry.getAdapter(datasource.getAddonId());

        long startTime = System.currentTimeMillis();

        Map<String, String> credentials = parseCredentials(datasource.getCredentialsJson());

        // URL is optional for some integrations (e.g. GitHub App)
        String urlToCheck = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;

        TestConnectionRequest request = TestConnectionRequest.builder()
                .addonId(datasource.getAddonId())
                .url(urlToCheck)
                .credentials(credentials)
                .build();

        TestConnectionResponse response = adapter.testConnection(request);
        long duration = System.currentTimeMillis() - startTime;

        // Record history event first (before status check)
        historyService.recordEvent(
                datasourceId,
                HistoryEventType.CONNECTION_TEST,
                response.isConnected() ? HistoryStatus.SUCCESS : HistoryStatus.FAILURE,
                response.getMessage(),
                null, // endpoint
                duration,
                "MANUAL"
        );

        // Update datasource status based on connection result
        if (response.isConnected()) {
            // Success: Update lastSyncAt and ensure status is ACTIVE (recovery)
            datasource.setLastSyncAt(Instant.now());
            if (datasource.getStatus() == DatasourceStatus.INACTIVE) {
                datasource.setStatus(DatasourceStatus.ACTIVE);
                log.info("Datasource {} recovered from INACTIVE to ACTIVE", datasourceId);
            }
            datasourceRepository.save(datasource);
            log.info("Connection test successful for datasource: {}", datasourceId);
        } else {
            // Failure: Check if we should mark as INACTIVE
            checkAndMarkInactive(datasource);
            log.warn("Connection test failed for datasource: {}", datasourceId);
        }

        return response;
    }

    @Transactional
    public TestConnectionResponse testNewConnection(CreateDatasourceRequest request) {
        log.info("Testing new connection for datasource: {}", request.getName());

        // Validate credentials before testing
        List<String> missingFields = request.getScmType().validateCredentials(request.getCredentials());
        if (!missingFields.isEmpty()) {
            throw new DatasourceException(DatasourceErrorCode.DATASOURCE_VALIDATION_ERROR,
                    "Missing required credential fields: " + String.join(", ", missingFields));
        }

        String addonId = request.getScmType().name().toLowerCase();
        IntegrationAdapter adapter = adapterRegistry.getAdapter(addonId);

        TestConnectionRequest testRequest = TestConnectionRequest.builder()
                .addonId(addonId)
                .url(request.getUrl())
                .credentials(request.getCredentials())
                .build();

        return adapter.testConnection(testRequest);
    }

    private Datasource findById(UUID id) {
        return datasourceRepository.findById(id)
                .orElseThrow(() -> new DatasourceNotFoundException(id));
    }

    private Map<String, String> parseCredentials(String credentialsJson) {
        try {
            return objectMapper.readValue(credentialsJson, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            log.error("Failed to parse credentials JSON", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to parse credentials", e);
        }
    }

    /**
     * Validates that the token in the new credentials is different from the current token.
     * Uses SCMType to extract the correct token field.
     * Throws DatasourceException if tokens are the same.
     */
    private void validateTokenChanged(Datasource datasource, Map<String, String> newCredentials) {
        try {
            // Parse current credentials (already decrypted by JPA converter)
            Map<String, String> currentCredentials = parseCredentials(datasource.getCredentialsJson());
            
            // Use SCMType to extract tokens
            String currentToken = datasource.getScmType().extractToken(currentCredentials);
            String newToken = datasource.getScmType().extractToken(newCredentials);
            
            // Compare tokens
            if (currentToken != null && newToken != null && currentToken.equals(newToken)) {
                log.warn("Attempted to update datasource {} with the same token", datasource.getId());
                throw new DatasourceException(DatasourceErrorCode.DATASOURCE_TOKEN_NOT_CHANGED,
                        "The provided token is the same as the current token. Please provide a different token.");
            }
            
        } catch (DatasourceException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to validate token change for datasource: {}", datasource.getId(), e);
            // Don't block update if validation fails - log and continue
        }
    }

    /**
     * Checks the last N connection tests and marks datasource as INACTIVE
     * if all of them failed (consecutive failures threshold).
     * 
     * @param datasource the datasource to check
     */
    private void checkAndMarkInactive(Datasource datasource) {
        try {
            List<DatasourceHistory> lastTests = historyService.getLastConnectionTests(
                    datasource.getId(), inactiveThreshold);
            
            // Need at least threshold number of tests to mark as inactive
            if (lastTests.size() < inactiveThreshold) {
                log.debug("Not enough connection tests ({}) to mark datasource {} as INACTIVE (threshold: {})",
                        lastTests.size(), datasource.getId(), inactiveThreshold);
                return;
            }
            
            // Check if all last N tests are failures
            boolean allFailures = lastTests.stream()
                    .allMatch(test -> test.getStatus() == HistoryStatus.FAILURE);
            
            if (allFailures && datasource.getStatus() != DatasourceStatus.INACTIVE) {
                datasource.setStatus(DatasourceStatus.INACTIVE);
                datasourceRepository.save(datasource);
                log.warn("Datasource {} marked as INACTIVE after {} consecutive failed connection tests",
                        datasource.getId(), inactiveThreshold);
            }
        } catch (Exception e) {
            log.error("Failed to check inactive status for datasource: {}", datasource.getId(), e);
            // Don't block the connection test if status check fails
        }
    }
}
