package com.bemacro.datasource.application.service;

import com.bemacro.common.port.GitAnalysisPort;
import com.bemacro.common.port.GitAnalysisPort.GitAnalysisRequest;
import com.bemacro.common.port.GitAnalysisPort.GitAnalysisResult;
import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.domain.exception.DatasourceNotFoundException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Service for triggering git analysis on datasources.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GitAnalysisService {

    private final DatasourceRepository datasourceRepository;
    private final GitAnalysisPort gitAnalysisPort;
    private final ObjectMapper objectMapper;

    /**
     * Triggers commit collection for a datasource.
     *
     * @param datasourceId the datasource to analyze
     * @param startDate    optional start date (defaults to 30 days ago)
     * @param endDate      optional end date (defaults to now)
     * @return analysis result
     */
    @Transactional(readOnly = true)
    public GitAnalysisResult analyzeCommits(UUID datasourceId, Instant startDate, Instant endDate) {
        log.info("Triggering git analysis for datasource: {}", datasourceId);

        Datasource datasource = datasourceRepository.findById(datasourceId)
                .orElseThrow(() -> new DatasourceNotFoundException(datasourceId));

        // Default date range: last 30 days
        if (startDate == null) {
            startDate = Instant.now().minus(30, ChronoUnit.DAYS);
        }
        if (endDate == null) {
            endDate = Instant.now();
        }

        String authToken = extractAuthToken(datasource.getCredentialsJson());

        GitAnalysisRequest request = new GitAnalysisRequest(
                datasourceId,
                datasource.getUrl().getValue(),
                authToken,
                startDate,
                endDate);

        return gitAnalysisPort.collectCommits(request);
    }

    /**
     * Extracts auth token from credentials JSON.
     */
    private String extractAuthToken(String credentialsJson) {
        try {
            JsonNode node = objectMapper.readTree(credentialsJson);
            // Try different token field names
            if (node.has("accessToken")) {
                return node.get("accessToken").asText();
            }
            if (node.has("token")) {
                return node.get("token").asText();
            }
            if (node.has("personalAccessToken")) {
                return node.get("personalAccessToken").asText();
            }
            log.warn("No auth token found in credentials");
            return null;
        } catch (JsonProcessingException e) {
            log.error("Failed to parse credentials JSON", e);
            return null;
        }
    }
}
