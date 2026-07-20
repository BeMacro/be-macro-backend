package com.bemacro.datasource.application.service;

import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.domain.exception.DatasourceErrorCode;
import com.bemacro.datasource.domain.exception.DatasourceException;
import com.bemacro.datasource.domain.exception.DatasourceNotFoundException;
import com.bemacro.datasource.application.port.output.IntegrationAdapterLookupPort;
import com.bemacro.datasource.application.port.output.IntegrationPort;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.exception.Assert;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service for handling datasource connection testing and status management.
 * Responsibilities:
 * - Test connection for existing and new datasources
 * - Manage ACTIVE/INACTIVE status based on consecutive failures
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DatasourceConnectionService {

    private final DatasourceRepository datasourceRepository;
    private final DatasourceHistoryService historyService;
    private final IntegrationAdapterLookupPort adapterRegistry;
    private final ObjectMapper objectMapper;

    @Value("${bemacro.datasource.inactive-threshold:5}")
    private int inactiveThreshold;

    /**
     * Tests connection for an existing datasource.
     * Records history, updates status based on result.
     */
    @Transactional
    public TestConnectionResponse testConnection(UUID datasourceId) {
        log.info("Testing connection for datasource: {}", datasourceId);

        Datasource datasource = findById(datasourceId);
        IntegrationPort adapter = adapterRegistry.getAdapter(datasource.getAddonId());

        long startTime = System.currentTimeMillis();
        Map<String, String> credentials = parseCredentials(datasource.getCredentialsJson());
        String url = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;

        TestConnectionRequest request = TestConnectionRequest.builder()
                .addonId(datasource.getAddonId())
                .url(url)
                .credentials(credentials)
                .build();

        TestConnectionResponse response = adapter.testConnection(request);
        long duration = System.currentTimeMillis() - startTime;

        // Record history event — message is sanitized first since adapter error
        // messages (e.g. from the underlying HTTP client) can embed the request URL
        // or headers, which may contain the credential value being tested.
        recordConnectionTest(datasourceId, response.isConnected(),
                redactCredentials(response.getMessage(), credentials), duration);

        // Update status based on result
        if (response.isConnected()) {
            handleConnectionSuccess(datasource);
        } else {
            handleConnectionFailure(datasource);
        }

        return response;
    }

    /**
     * Tests connection for a new datasource (before saving).
     * No history recorded, no status updates.
     */
    public TestConnectionResponse testNewConnection(CreateDatasourceRequest request) {
        log.info("Testing new connection for: {}", request.getName());

        // Validate credentials
        List<String> missingFields = request.getScmType().validateCredentials(request.getCredentials());
        Assert.requireState(
                missingFields.isEmpty(),
                DatasourceErrorCode.DATASOURCE_VALIDATION_ERROR,
                "error.missingCredentialFields",
                String.join(", ", missingFields)
        );

        String addonId = request.getScmType().getAdapterName();
        IntegrationPort adapter = adapterRegistry.getAdapter(addonId);

        TestConnectionRequest testRequest = TestConnectionRequest.builder()
                .addonId(addonId)
                .url(request.getUrl())
                .credentials(request.getCredentials())
                .build();

        return adapter.testConnection(testRequest);
    }

    // ========================
    // Private Helper Methods
    // ========================

    /**
     * Strips any occurrence of a credential value out of a message before it's
     * persisted to history (readable to anyone with datasource.view) and returned
     * to the API caller — protects against adapters/HTTP clients that echo the
     * request URL or headers (which may contain the token) into error messages.
     */
    private String redactCredentials(String message, Map<String, String> credentials) {
        if (message == null || MapUtils.isEmpty(credentials)) {
            return message;
        }
        String sanitized = message;
        for (String value : credentials.values()) {
            if (StringUtils.isNotBlank(value)) {
                sanitized = sanitized.replace(value, "***REDACTED***");
            }
        }
        return sanitized;
    }

    private void recordConnectionTest(UUID datasourceId, boolean success, String message, long duration) {
        historyService.recordEvent(
                datasourceId,
                HistoryEventType.CONNECTION_TEST,
                success ? HistoryStatus.SUCCESS : HistoryStatus.FAILURE,
                message,
                null,
                duration,
                "MANUAL"
        );
    }

    private void handleConnectionSuccess(Datasource datasource) {
        datasource.setLastSyncAt(Instant.now());

        // Recovery: INACTIVE -> ACTIVE
        if (datasource.getStatus() == DatasourceStatus.INACTIVE) {
            datasource.setStatus(DatasourceStatus.ACTIVE);
            log.info("Datasource {} recovered: INACTIVE -> ACTIVE", datasource.getId());
        }

        datasourceRepository.save(datasource);
        log.info("Connection test successful for datasource: {}", datasource.getId());
    }

    private void handleConnectionFailure(Datasource datasource) {
        log.warn("Connection test failed for datasource: {}", datasource.getId());
        checkAndMarkInactive(datasource);
    }

    /**
     * Checks the last N connection tests.
     * If all failed consecutively, marks datasource as INACTIVE.
     */
    private void checkAndMarkInactive(Datasource datasource) {
        try {
            List<DatasourceHistory> lastTests = historyService.getLastConnectionTests(
                    datasource.getId(), inactiveThreshold);

            if (lastTests.size() < inactiveThreshold) {
                log.debug("Not enough tests ({}/{}) to mark {} as INACTIVE",
                        lastTests.size(), inactiveThreshold, datasource.getId());
                return;
            }

            boolean allFailures = lastTests.stream()
                    .allMatch(test -> test.getStatus() == HistoryStatus.FAILURE);

            if (allFailures && datasource.getStatus() != DatasourceStatus.INACTIVE) {
                datasource.setStatus(DatasourceStatus.INACTIVE);
                datasourceRepository.save(datasource);
                log.warn("Datasource {} marked INACTIVE after {} consecutive failures",
                        datasource.getId(), inactiveThreshold);
            }
        } catch (RuntimeException e) {
            log.error("Failed to check inactive status for datasource: {}", datasource.getId(), e);
        }
    }

    private Datasource findById(UUID id) {
        return datasourceRepository.findById(id)
                .orElseThrow(() -> new DatasourceNotFoundException(id));
    }

    private Map<String, String> parseCredentials(String credentialsJson) {
        try {
            return objectMapper.readValue(credentialsJson, new TypeReference<>() {});
        } catch (JacksonException e) {
            log.error("Failed to parse credentials JSON", e);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to parse credentials", e);
        }
    }
}
