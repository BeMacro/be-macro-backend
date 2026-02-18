package com.bemacro.specification.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.domain.entity.WorkItemSource;
import com.bemacro.integration.core.application.port.output.IntegrationSpecificationPort;
import com.bemacro.integration.core.presentation.model.specification.WorkItem;
import com.bemacro.integration.core.presentation.model.scm.WorkItemPayload;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.domain.repository.WorkItemSourceRepository;
import com.bemacro.specification.model.enums.AnalysisStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service responsible for the "Collector" phase.
 * Fetches raw data from integrations and saves it to the WorkItemSource table
 * (Black Box).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WorkItemCollectorService {

    private final SpecificationAnalysisRepository analysisRepository;
    private final WorkItemSourceRepository workItemSourceRepository;
    private final DatasourceRepository datasourceRepository;
    private final DatasourceService datasourceService;
    private final Map<String, IntegrationSpecificationPort> specificationAdapters;
    private final WorkItemProcessorService processorService;

    @Transactional
    public void syncAnalysis(UUID analysisId) {
        log.info("Starting sync for analysis: {}", analysisId);

        SpecificationAnalysis analysis = Assert.requirePresent(
                analysisRepository.findById(analysisId),
                ErrorCode.NOT_FOUND, "error.notFound");

        UUID datasourceId = analysis.getDatasourceId();
        Datasource datasource = Assert.requirePresent(
                datasourceRepository.findById(datasourceId),
                ErrorCode.NOT_FOUND, "error.notFound");

        IntegrationSpecificationPort adapter = getAdapter(datasource.getScmType().getAdapterName());
        String url = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;
        String token = datasourceService.getToken(datasourceId);

        Instant since = workItemSourceRepository.findLatestSourceUpdate(datasourceId).orElse(null);

        log.info("Fetching payloads for analysis: {} project: {} since: {}", analysisId, analysis.getProjectKey(), since);

        try {
            List<WorkItem> workItems = fetchWorkItems(adapter, url, token, analysis, since);
            List<WorkItemPayload> payloads = workItems.stream()
                    .map(this::toWorkItemPayload)
                    .collect(Collectors.toList());

            log.info("Fetched {} payloads. Starting UPSERT...", payloads.size());
            savePayloads(datasourceId, payloads);

            analysis.setLastSyncAt(Instant.now());
            // Do not set IDLE yet, hand over to processor
            analysisRepository.save(analysis);

            // Trigger Processing
            processorService.processAnalysis(analysisId);

        } catch (Exception e) {
            log.error("Sync failed for analysis: {}", analysisId, e);
            analysis.setStatus(AnalysisStatus.FAILED);
            analysis.setLastError(e.getMessage());
            analysisRepository.save(analysis);
        }
    }

    private WorkItemPayload toWorkItemPayload(WorkItem item) {
        return WorkItemPayload.builder()
                .externalId(item.getId())
                .externalKey(item.getKey() != null ? item.getKey() : item.getId())
                .updatedAt(item.getUpdatedAt() != null ? item.getUpdatedAt() : Instant.now())
                .rawJsonPayload(item.getRawJsonPayload())
                .build();
    }

    private void savePayloads(UUID datasourceId, List<WorkItemPayload> items) {
        for (WorkItemPayload item : items) {
            Optional<WorkItemSource> existingOpt = workItemSourceRepository
                    .findByDatasourceIdAndExternalId(datasourceId, item.getExternalId());

            WorkItemSource source;
            if (existingOpt.isPresent()) {
                source = existingOpt.get();
                if (item.getUpdatedAt().isAfter(source.getSourceUpdatedAt())) {
                    source.setJsonPayload(item.getRawJsonPayload());
                    source.setSourceUpdatedAt(item.getUpdatedAt());
                    source.setExternalKey(item.getExternalKey());
                    source.setFetchedAt(Instant.now());
                    source.setDirty(true);
                }
            } else {
                source = WorkItemSource.builder()
                        .datasourceId(datasourceId)
                        .externalId(item.getExternalId())
                        .externalKey(item.getExternalKey())
                        .jsonPayload(item.getRawJsonPayload())
                        .sourceUpdatedAt(item.getUpdatedAt())
                        .fetchedAt(Instant.now())
                        .isDirty(true)
                        .build();
            }
            workItemSourceRepository.save(source);
        }
    }

    /**
     * Fetches work items for the analysis.
     * Supports Azure-specific options (team, areaPaths) when configured.
     */
    private List<WorkItem> fetchWorkItems(
            IntegrationSpecificationPort adapter,
            String url,
            String token,
            SpecificationAnalysis analysis,
            Instant since
    ) {
        // Build options map for Azure-specific features
        Map<String, Object> options = buildOptions(analysis);
        boolean hasOptions = !options.isEmpty();

        log.info("Fetching work items for project: {} (options: {})",
                analysis.getProjectKey(), hasOptions ? options.keySet() : "none");

        if (hasOptions) {
            return adapter.fetchWorkItemsWithOptions(url, token, analysis.getProjectKey(),
                    analysis.getBoardId(), since, options);
        } else {
            return adapter.fetchWorkItems(url, token, analysis.getProjectKey(),
                    analysis.getBoardId(), since);
        }
    }

    /**
     * Builds platform-specific options from analysis configuration.
     * Currently supports Azure DevOps options: team, areaPaths.
     */
    private Map<String, Object> buildOptions(SpecificationAnalysis analysis) {
        Map<String, Object> options = new HashMap<>();

        // Azure DevOps specific: Team
        if (analysis.getTeam() != null && !analysis.getTeam().isBlank()) {
            options.put("team", analysis.getTeam());
        }

        // Azure DevOps specific: Area Paths
        List<String> areaPaths = analysis.getAreaPaths();
        if (areaPaths != null && !areaPaths.isEmpty()) {
            options.put("areaPaths", areaPaths);
        }

        return options;
    }

    private IntegrationSpecificationPort getAdapter(String adapterName) {
        IntegrationSpecificationPort adapter = specificationAdapters.get(adapterName);
        Assert.notNull(adapter, ErrorCode.BAD_REQUEST, "error.unsupportedIntegration", adapterName);
        return adapter;
    }
}
