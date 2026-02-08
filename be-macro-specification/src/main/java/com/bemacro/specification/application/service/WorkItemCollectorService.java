package com.bemacro.specification.application.service;

import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.domain.entity.WorkItemSource;
import com.bemacro.integration.core.adapter.IntegrationSpecificationAdapter;
import com.bemacro.integration.core.model.specification.WorkItem;
import com.bemacro.integration.core.model.scm.WorkItemPayload;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.domain.repository.WorkItemSourceRepository;
import com.bemacro.specification.model.enums.AnalysisStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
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
    private final Map<String, IntegrationSpecificationAdapter> specificationAdapters;
    private final WorkItemProcessorService processorService;

    @Transactional
    public void syncAnalysis(UUID analysisId) {
        log.info("Starting sync for analysis: {}", analysisId);

        SpecificationAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));

        UUID datasourceId = analysis.getDatasourceId();
        Datasource datasource = datasourceRepository.findById(datasourceId)
                .orElseThrow(() -> new IllegalArgumentException("Datasource not found"));

        IntegrationSpecificationAdapter adapter = getAdapter(datasource.getScmType().name());
        String url = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;
        String token = datasourceService.getToken(datasourceId);

        Instant since = workItemSourceRepository.findLatestSourceUpdate(datasourceId).orElse(null);

        log.info("Fetching payloads for project: {} since: {}", analysis.getProjectKey(), since);

        try {
            List<WorkItem> workItems = adapter.fetchWorkItems(
                    url, token, analysis.getProjectKey(), analysis.getBoardId(), since);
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

    private IntegrationSpecificationAdapter getAdapter(String typeName) {
        String beanName = typeName.toLowerCase();
        IntegrationSpecificationAdapter adapter = specificationAdapters.get(beanName);
        if (adapter == null) {
            throw new IllegalArgumentException("No specification adapter found for: " + typeName);
        }
        return adapter;
    }
}
