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
import com.bemacro.datasource.model.enums.IntegrationCategory;
import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.datasource.application.mapper.DatasourceMapper;
import com.bemacro.domain.valueobject.Url;
import com.bemacro.exception.Assert;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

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
    private final DatasourceConnectionService connectionService;
    private final DatasourceMapper datasourceDataAccessMapper;
    private final ObjectMapper objectMapper;
    private final CurrentUserProvider currentUserProvider;

    // ========================
    // CRUD Operations
    // ========================

    @Transactional
    public DatasourceResponse create(CreateDatasourceRequest request) {
        log.info("Creating datasource: {}", request.getName());

        validateNameUnique(request.getName());
        validateCredentials(request);
        if (request.getScmType().isRequiresRequestUrl() && StringUtils.isBlank(request.getUrl())) {
            throw new BusinessException(DatasourceErrorCode.DATASOURCE_VALIDATION_ERROR, "error.urlRequired");
        }

        Datasource datasource = buildDatasource(request);
        Datasource saved = datasourceRepository.save(datasource);

        log.info("Created datasource with ID: {}", saved.getId());
        return datasourceDataAccessMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public DatasourceResponse getById(UUID id) {
        return datasourceDataAccessMapper.toResponse(findById(id));
    }

    @Transactional(readOnly = true)
    public List<DatasourceResponse> getAll() {
        return datasourceRepository.findAll().stream()
                .map(datasourceDataAccessMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DatasourceResponse> getAllByCategory(IntegrationCategory category) {
        log.debug("Fetching datasources by category: {}", category);
        return datasourceRepository.findAllByScmTypeIn(SCMType.getByCategory(category)).stream()
                .map(datasourceDataAccessMapper::toResponse)
                .toList();
    }

    @Transactional
    public DatasourceResponse update(UUID id, UpdateDatasourceRequest request) {
        log.info("Updating datasource: {}", id);

        Datasource datasource = findById(id);

        datasource.setName(request.getName());
        datasource.setDescription(request.getDescription());
        datasource.setUrl(parseUrl(request.getUrl()));

        // If credentials are updated, check if token changed
        boolean tokenChanged = false;
        if (hasCredentialsUpdate(request)) {
            tokenChanged = isTokenChanged(datasource, request.getCredentials());
            updateCredentials(datasource, request.getCredentials());
        }

        Datasource saved = datasourceRepository.save(datasource);
        log.info("Updated datasource: {}", id);

        // If token changed, automatically test connection
        if (tokenChanged) {
            log.info("Token changed for datasource {}, testing connection automatically", id);
            try {
                connectionService.testConnection(id);
            } catch (RuntimeException e) {
                log.warn("Automatic connection test failed after token update for datasource: {}", id, e);
                // Don't fail the update, just log the warning
            }
        }

        return datasourceDataAccessMapper.toResponse(saved);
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
        Assert.requireState(
                !datasourceRepository.existsByName(name),
                DatasourceErrorCode.DATASOURCE_NAME_CONFLICT,
                "error.datasourceNameConflict",
                name
        );
    }

    private void validateCredentials(CreateDatasourceRequest request) {
        List<String> missingFields = request.getScmType().validateCredentials(request.getCredentials());
        Assert.requireState(
                missingFields.isEmpty(),
                DatasourceErrorCode.DATASOURCE_VALIDATION_ERROR,
                "error.missingCredentialFields",
                String.join(", ", missingFields)
        );
    }

    private void validateNoDependencies(UUID datasourceId) {
        List<DatasourceRelation> relations = relationRepository.findAllByDatasourceId(datasourceId);
        if (CollectionUtils.isNotEmpty(relations)) {
            List<String> dependentTypes = relations.stream()
                    .map(DatasourceRelation::getRelatedEntityType)
                    .distinct()
                    .toList();
            throw new DatasourceInUseException(dependentTypes);
        }
    }

    /**
     * Checks if the token has changed between current and new credentials.
     * Returns true if token changed, false if same or error occurred.
     */
    private boolean isTokenChanged(Datasource datasource, Map<String, String> newCredentials) {
        try {
            Map<String, String> currentCredentials = parseCredentials(datasource.getCredentialsJson());

            String currentToken = datasource.getScmType().extractToken(currentCredentials);
            String newToken = datasource.getScmType().extractToken(newCredentials);

            // If tokens are different, return true
            if (Objects.isNull(currentToken) && Objects.nonNull(newToken)) {
                return true; // Token was added
            }
            if (Objects.nonNull(currentToken) && Objects.isNull(newToken)) {
                return true; // Token was removed
            }
            if (Objects.nonNull(currentToken) && Objects.nonNull(newToken) && !currentToken.equals(newToken)) {
                return true; // Token changed
            }
            return false; // Tokens are the same
        } catch (RuntimeException e) {
            log.error("Failed to check token change for datasource: {}", datasource.getId(), e);
            return false; // On error, assume no change
        }
    }

    /**
     * Validates that the token in the new credentials is different from the current token.
     * Throws exception if tokens are the same.
     */
    private void validateTokenChanged(Datasource datasource, Map<String, String> newCredentials) {
        Assert.requireState(
                isTokenChanged(datasource, newCredentials),
                DatasourceErrorCode.DATASOURCE_TOKEN_NOT_CHANGED,
                "error.tokenNotChanged"
        );
    }

    // ========================
    // Builder & Conversion Helpers
    // ========================

    private Datasource buildDatasource(CreateDatasourceRequest request) {
        Datasource datasource = datasourceDataAccessMapper.toEntity(request);
        datasource.setUrl(parseUrl(request.getUrl()));
        datasource.setStatus(DatasourceStatus.ACTIVE);
        datasource.setAddonId(request.getScmType().name().toLowerCase());
        datasource.setCredentialsJson(serializeCredentials(request.getCredentials()));
        return datasource;
    }

    private Url parseUrl(String url) {
        return StringUtils.isNotBlank(url) ? Url.of(url) : null;
    }

    private boolean hasCredentialsUpdate(UpdateDatasourceRequest request) {
        return MapUtils.isNotEmpty(request.getCredentials());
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
                .scmType(Objects.nonNull(datasource.getScmType()) ? datasource.getScmType().name() : null)
                .deletedBy(getCurrentUsername())
                .deletedByUserId(resolveCurrentUserId())
                .deletionReason("User requested deletion")
                .build();
        auditRepository.save(audit);
    }

    private UUID resolveCurrentUserId() {
        return currentUserProvider.getCurrentUser()
                .map(CurrentUser::getId)
                .orElse(null);
    }

    private Datasource findById(UUID id) {
        return datasourceRepository.findById(id)
                .orElseThrow(() -> new DatasourceNotFoundException(id));
    }

    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (Objects.nonNull(auth) && auth.isAuthenticated()) ? auth.getName() : "system";
    }

    // ========================
    // Public Accessors for Integration
    // ========================

    /**
     * Gets the token for a datasource. Used by integration modules.
     * @param datasourceId the datasource ID
     * @return the decrypted token
     * @throws DatasourceException if token cannot be extracted
     */
    @Transactional(readOnly = true)
    public String getToken(UUID datasourceId) {
        Datasource datasource = findById(datasourceId);
        Assert.notBlank(
                datasource.getCredentialsJson(),
                DatasourceErrorCode.DATASOURCE_VALIDATION_ERROR,
                "error.datasourceCredentialsMissing"
        );
        Map<String, String> credentials = parseCredentials(datasource.getCredentialsJson());
        String token = datasource.getScmType().extractToken(credentials);
        Assert.notBlank(
                token,
                DatasourceErrorCode.DATASOURCE_VALIDATION_ERROR,
                "error.tokenNotFound"
        );
        return token;
    }

}
