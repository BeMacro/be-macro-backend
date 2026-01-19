package com.bemacro.datasource.application.service;

import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.presentation.mapper.DatasourceMapper;
import com.bemacro.datasource.model.dto.request.UpdateDatasourceRequest;
import com.bemacro.datasource.domain.entity.DatasourceRelation;
import com.bemacro.datasource.application.port.output.DatasourceRelationRepository;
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
    private final DatasourceRelationRepository relationRepository;
    private final DatasourceMapper datasourceMapper;
    private final IntegrationAdapterRegistry adapterRegistry;
    private final ObjectMapper objectMapper;
    private final DatasourceHistoryService historyService;

    @Transactional
    public DatasourceResponse create(CreateDatasourceRequest request) {
        log.info("Creating datasource: {}", request.getName());

        if (datasourceRepository.existsByName(request.getName())) {
            throw new DatasourceException(DatasourceErrorCode.DATASOURCE_NAME_CONFLICT,
                    "Datasource name conflict", request.getName());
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

        boolean credentialsUpdated = request.getCredentials() != null; // Typed object, not map isEmpty check

        String currentUrl = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;
        boolean urlChanged = !java.util.Objects.equals(currentUrl, request.getUrl());

        if (credentialsUpdated || urlChanged) {
            Map<String, String> credentialsToUse;
            if (credentialsUpdated) {
                credentialsToUse = objectMapper.convertValue(request.getCredentials(),
                        new TypeReference<Map<String, String>>() {
                        });
            } else {
                credentialsToUse = parseCredentials(datasource.getCredentialsJson());
            }
        }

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
                // Check if token has changed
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

        List<DatasourceRelation> relations = relationRepository.findAllByDatasourceId(id);
        if (!relations.isEmpty()) {
            List<String> dependentItemNames = relations.stream()
                    .map(DatasourceRelation::getRelatedEntityType)
                    .distinct()
                    .collect(Collectors.toList());

            throw new DatasourceInUseException(dependentItemNames);
        }

        datasource.setStatus(DatasourceStatus.INACTIVE);
        datasourceRepository.save(datasource);

        log.info("Deleted datasource: {}", id);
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

        if (response.isConnected()) {
            datasource.setLastSyncAt(Instant.now());
            datasourceRepository.save(datasource);
            log.info("Connection test successful for datasource: {}", datasourceId);
        } else {
            log.warn("Connection test failed for datasource: {}", datasourceId);
        }

        // Record history event directly (synchronous operation)
        historyService.recordEvent(
                datasourceId,
                HistoryEventType.CONNECTION_TEST,
                response.isConnected() ? HistoryStatus.SUCCESS : HistoryStatus.FAILURE,
                response.getMessage(),
                null, // endpoint
                duration,
                "MANUAL"
        );

        return response;
    }

    @Transactional
    public TestConnectionResponse testNewConnection(CreateDatasourceRequest request) {
        log.info("Testing new connection for datasource: {}", request.getName());

        String addonId = request.getScmType().name().toLowerCase();
        IntegrationAdapter adapter = adapterRegistry.getAdapter(addonId);

        Map<String, String> credentials = objectMapper.convertValue(request.getCredentials(),
                new TypeReference<Map<String, String>>() {
                });

        TestConnectionRequest testRequest = TestConnectionRequest.builder()
                .addonId(addonId)
                .url(request.getUrl())
                .credentials(credentials)
                .build();

        return adapter.testConnection(testRequest);
    }

    private Datasource findById(UUID id) {
        return datasourceRepository.findById(id)
                .orElseThrow(() -> new DatasourceNotFoundException(id));
    }

    private Map<String, String> parseCredentials(String credentialsJson) {
        try {
            return objectMapper.readValue(credentialsJson, new TypeReference<Map<String, String>>() {
            });
        } catch (JsonProcessingException e) {
            log.error("Failed to parse credentials JSON", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to parse credentials", e);
        }
    }

    /**
     * Validates that the token in the new credentials is different from the current token.
     * Throws DatasourceException if tokens are the same.
     */
    private void validateTokenChanged(Datasource datasource, Object newCredentials) {
        try {
            // Parse current credentials (already decrypted by JPA converter)
            Map<String, String> currentCredentials = parseCredentials(datasource.getCredentialsJson());
            
            // Convert new credentials to map
            Map<String, String> newCredentialsMap = objectMapper.convertValue(newCredentials,
                    new TypeReference<Map<String, String>>() {
                    });
            
            // Extract token based on SCM type
            String currentToken = extractToken(currentCredentials, datasource.getScmType());
            String newToken = extractToken(newCredentialsMap, datasource.getScmType());
            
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
            // This allows updates even if credential structure is unexpected
        }
    }

    /**
     * Extracts the token from credentials map.
     * All SCM types use "token" key (GitHub PAT, GitLab PAT, Bitbucket token, etc.),
     * except Azure DevOps which uses "personalAccessToken" key.
     * This method tries "token" first, then falls back to "personalAccessToken".
     */
    private String extractToken(Map<String, String> credentials, com.bemacro.datasource.model.enums.SCMType scmType) {
        if (credentials == null) {
            return null;
        }
        
        // Try "token" first (GitHub PAT, GitLab PAT, Bitbucket token, etc.)
        String token = credentials.get("token");
        if (token != null) {
            return token;
        }
        
        // Fallback to "personalAccessToken" for Azure DevOps
        return credentials.get("personalAccessToken");
    }

}
