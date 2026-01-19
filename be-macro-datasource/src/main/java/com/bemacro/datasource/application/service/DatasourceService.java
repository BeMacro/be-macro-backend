package com.bemacro.datasource.application.service;

import com.bemacro.datasource.application.port.output.DatasourceDeletionAuditRepository;
import com.bemacro.datasource.application.port.output.DatasourceRelationRepository;
import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.domain.entity.DatasourceDeletionAudit;
import com.bemacro.datasource.domain.entity.DatasourceRelation;
import com.bemacro.datasource.domain.exception.DatasourceErrorCode;
import com.bemacro.datasource.domain.exception.DatasourceException;
import com.bemacro.datasource.domain.exception.DatasourceInUseException;
import com.bemacro.datasource.domain.exception.DatasourceNotFoundException;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.request.UpdateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.presentation.mapper.DatasourceMapper;
import com.bemacro.domain.valueobject.Url;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for datasource CRUD operations.
 * Responsibilities:
 * - Create, Read, Update, Delete datasources
 * - Credential validation and token change detection
 * - Audit logging on deletion
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DatasourceService {

    private final DatasourceRepository datasourceRepository;
    private final DatasourceRelationRepository relationRepository;
    private final DatasourceHistoryService historyService;
    private final DatasourceDeletionAuditRepository auditRepository;
    private final DatasourceMapper datasourceMapper;
    private final ObjectMapper objectMapper;

    // ========================
    // CRUD Operations
    // ========================

    @Transactional
    public DatasourceResponse create(CreateDatasourceRequest request) {
        log.info("Creating datasource: {}", request.getName());

        validateNameUnique(request.getName());
        validateCredentials(request);

        Datasource datasource = buildDatasource(request);
        Datasource saved = datasourceRepository.save(datasource);

        log.info("Created datasource with ID: {}", saved.getId());
        return datasourceMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public DatasourceResponse getById(UUID id) {
        return datasourceMapper.toResponse(findById(id));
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

        datasource.setName(request.getName());
        datasource.setDescription(request.getDescription());
        datasource.setUrl(parseUrl(request.getUrl()));

        if (hasCredentialsUpdate(request)) {
            updateCredentials(datasource, request.getCredentials());
        }

        Datasource saved = datasourceRepository.save(datasource);
        log.info("Updated datasource: {}", id);

        return datasourceMapper.toResponse(saved);
    }

    @Transactional
    public void delete(UUID id) {
        log.info("Deleting datasource: {}", id);

        Datasource datasource = findById(id);
        validateNoDependencies(id);

        // 1. Audit log (who deleted what and when)
        saveAuditLog(datasource);

        // 2. Delete history logs
        historyService.deleteByDatasourceId(id);

        // 3. Hard delete datasource
        datasourceRepository.delete(datasource);

        log.info("Deleted datasource: {}", id);
    }

    // ========================
    // Validation Helpers
    // ========================

    private void validateNameUnique(String name) {
        if (datasourceRepository.existsByName(name)) {
            throw new DatasourceException(DatasourceErrorCode.DATASOURCE_NAME_CONFLICT,
                    "Datasource name conflict", name);
        }
    }

    private void validateCredentials(CreateDatasourceRequest request) {
        List<String> missingFields = request.getScmType().validateCredentials(request.getCredentials());
        if (!missingFields.isEmpty()) {
            throw new DatasourceException(DatasourceErrorCode.DATASOURCE_VALIDATION_ERROR,
                    "Missing required credential fields: " + String.join(", ", missingFields));
        }
    }

    private void validateNoDependencies(UUID datasourceId) {
        List<DatasourceRelation> relations = relationRepository.findAllByDatasourceId(datasourceId);
        if (!relations.isEmpty()) {
            List<String> dependentTypes = relations.stream()
                    .map(DatasourceRelation::getRelatedEntityType)
                    .distinct()
                    .collect(Collectors.toList());
            throw new DatasourceInUseException(dependentTypes);
        }
    }

    private void validateTokenChanged(Datasource datasource, Map<String, String> newCredentials) {
        try {
            Map<String, String> currentCredentials = parseCredentials(datasource.getCredentialsJson());

            String currentToken = datasource.getScmType().extractToken(currentCredentials);
            String newToken = datasource.getScmType().extractToken(newCredentials);

            if (currentToken != null && currentToken.equals(newToken)) {
                log.warn("Attempted to update datasource {} with same token", datasource.getId());
                throw new DatasourceException(DatasourceErrorCode.DATASOURCE_TOKEN_NOT_CHANGED,
                        "The provided token is the same as the current token. Please provide a different token.");
            }
        } catch (DatasourceException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to validate token change for datasource: {}", datasource.getId(), e);
        }
    }

    // ========================
    // Builder & Conversion Helpers
    // ========================

    private Datasource buildDatasource(CreateDatasourceRequest request) {
        Datasource datasource = datasourceMapper.toEntity(request);
        datasource.setUrl(parseUrl(request.getUrl()));
        datasource.setStatus(DatasourceStatus.ACTIVE);
        datasource.setAddonId(request.getScmType().name().toLowerCase());
        datasource.setCredentialsJson(serializeCredentials(request.getCredentials()));
        return datasource;
    }

    private Url parseUrl(String url) {
        return (url != null && !url.isBlank()) ? Url.of(url) : null;
    }

    private boolean hasCredentialsUpdate(UpdateDatasourceRequest request) {
        return request.getCredentials() != null && !request.getCredentials().isEmpty();
    }

    private void updateCredentials(Datasource datasource, Map<String, String> newCredentials) {
        validateTokenChanged(datasource, newCredentials);
        datasource.setCredentialsJson(serializeCredentials(newCredentials));
    }

    private String serializeCredentials(Map<String, String> credentials) {
        try {
            return objectMapper.writeValueAsString(credentials);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize credentials", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Credential processing failed", e);
        }
    }

    private Map<String, String> parseCredentials(String credentialsJson) {
        try {
            return objectMapper.readValue(credentialsJson, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            log.error("Failed to parse credentials JSON", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to parse credentials", e);
        }
    }

    private void saveAuditLog(Datasource datasource) {
        DatasourceDeletionAudit audit = DatasourceDeletionAudit.builder()
                .deletedDatasourceId(datasource.getId())
                .deletedDatasourceName(datasource.getName())
                .scmType(datasource.getScmType() != null ? datasource.getScmType().name() : null)
                .deletedBy("system") // TODO: Get from SecurityContext
                .deletedByUserId(null) // TODO: Get from SecurityContext
                .deletionReason("User requested deletion")
                .build();
        auditRepository.save(audit);
    }

    private Datasource findById(UUID id) {
        return datasourceRepository.findById(id)
                .orElseThrow(() -> new DatasourceNotFoundException(id));
    }
}
