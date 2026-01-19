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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
public class DatasourceService {

    private final DatasourceRepository datasourceRepository;
    private final DatasourceRelationRepository relationRepository;
    private final DatasourceMapper datasourceMapper;
    private final IntegrationAdapterRegistry adapterRegistry;
    private final ObjectMapper objectMapper;
    private final DatasourceHistoryService historyService;
    private final DatasourceDeletionAuditRepository auditRepository;
    private final DatasourceHistoryJpaRepository historyJpaRepository;
    private final ApplicationContext applicationContext;

    @Autowired
    public DatasourceService(
            DatasourceRepository datasourceRepository,
            DatasourceRelationRepository relationRepository,
            DatasourceMapper datasourceMapper,
            IntegrationAdapterRegistry adapterRegistry,
            ObjectMapper objectMapper,
            DatasourceHistoryService historyService,
            DatasourceDeletionAuditRepository auditRepository,
            DatasourceHistoryJpaRepository historyJpaRepository,
            ApplicationContext applicationContext) {
        this.datasourceRepository = datasourceRepository;
        this.relationRepository = relationRepository;
        this.datasourceMapper = datasourceMapper;
        this.adapterRegistry = adapterRegistry;
        this.objectMapper = objectMapper;
        this.historyService = historyService;
        this.auditRepository = auditRepository;
        this.historyJpaRepository = historyJpaRepository;
        this.applicationContext = applicationContext;
    }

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
        if (!relations.isEmpty()) {
            List<String> dependentItemNames = relations.stream()
                    .map(DatasourceRelation::getRelatedEntityType)
                    .distinct()
                    .collect(Collectors.toList());

            throw new DatasourceInUseException(dependentItemNames);
        }

        // Check for SpecificationAnalysis (optional dependency)
        try {
            Object specRepo = applicationContext.getBean("specificationAnalysisRepository");
            if (specRepo != null) {
                @SuppressWarnings("unchecked")
                java.util.List<?> analyses = ((org.springframework.data.jpa.repository.JpaRepository<?, UUID>) specRepo)
                        .findAll()
                        .stream()
                        .filter(analysis -> {
                            try {
                                java.lang.reflect.Method method = analysis.getClass().getMethod("getDatasourceId");
                                Object dsId = method.invoke(analysis);
                                return id.equals(dsId);
                            } catch (Exception e) {
                                return false;
                            }
                        })
                        .collect(Collectors.toList());
                
                if (!analyses.isEmpty()) {
                    throw new DatasourceException(DatasourceErrorCode.DATASOURCE_IN_USE,
                            "Datasource cannot be deleted because it is used by SpecificationAnalysis");
                }
            }
        } catch (org.springframework.beans.factory.NoSuchBeanDefinitionException e) {
            // SpecificationAnalysis module not available, skip check
            log.debug("SpecificationAnalysisRepository not available, skipping check");
        } catch (DatasourceException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Failed to check SpecificationAnalysis dependencies: {}", e.getMessage());
        }

        // Create audit log before deletion
        DatasourceDeletionAudit audit = DatasourceDeletionAudit.builder()
                .deletedDatasourceId(id)
                .deletedDatasourceName(datasource.getName())
                .scmType(datasource.getScmType() != null ? datasource.getScmType().name() : null)
                .deletedBy("system") // TODO: Get from SecurityContext
                .deletedByUserId(null) // TODO: Get from SecurityContext
                .deletionReason("User requested deletion")
                .build();
        auditRepository.save(audit);

        // Delete related entities (cascade delete)
        // 1. Delete DatasourceRelations
        relationRepository.deleteAll(relations);

        // 2. Delete DatasourceHistory
        historyJpaRepository.deleteByDatasourceId(id);

        // 3. Delete Git module entities (Commit, PullRequest, PullRequestSyncState)
        try {
            // Delete Commits
            Object commitRepo = applicationContext.getBean("commitRepositoryAdapter");
            if (commitRepo != null) {
                java.lang.reflect.Method method = commitRepo.getClass().getMethod("deleteByDatasourceId", UUID.class);
                method.invoke(commitRepo, id);
            }
        } catch (Exception e) {
            log.debug("Failed to delete Commits (git module may not be available): {}", e.getMessage());
        }

        try {
            // Delete PullRequests
            Object prRepo = applicationContext.getBean("pullRequestRepositoryAdapter");
            if (prRepo != null) {
                java.lang.reflect.Method method = prRepo.getClass().getMethod("deleteByDatasourceId", UUID.class);
                method.invoke(prRepo, id);
            }
        } catch (Exception e) {
            log.debug("Failed to delete PullRequests (git module may not be available): {}", e.getMessage());
        }

        try {
            // Delete PullRequestSyncState
            Object syncStateRepo = applicationContext.getBean("pullRequestSyncStateRepositoryAdapter");
            if (syncStateRepo != null) {
                java.lang.reflect.Method method = syncStateRepo.getClass().getMethod("deleteByDatasourceId", UUID.class);
                method.invoke(syncStateRepo, id);
            }
        } catch (Exception e) {
            log.debug("Failed to delete PullRequestSyncState (git module may not be available): {}", e.getMessage());
        }

        // Finally, delete the datasource itself (hard delete)
        datasourceRepository.delete(datasource);

        log.info("Deleted datasource: {} (hard delete with cascade)", id);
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
}
