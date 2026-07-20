package com.bemacro.specification.application.service;

import com.bemacro.domain.entity.WorkItemSource;
import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.specification.application.service.extractor.AzureWorkItemExtractor;
import com.bemacro.specification.application.service.extractor.JiraWorkItemExtractor;
import com.bemacro.specification.application.service.extractor.WorkItemExtractor;
import com.bemacro.specification.domain.entity.PhaseConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.application.port.output.SpecificationAnalysisRepository;
import com.bemacro.specification.application.port.output.SpecificationItemRepository;
import com.bemacro.specification.application.port.output.WorkItemSourceRepository;
import com.bemacro.specification.model.enums.AnalysisStatus;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Service for processing work items from raw JSON sources.
 * Uses Strategy Pattern with WorkItemExtractor implementations for different
 * providers.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WorkItemProcessorService {

    private final SpecificationAnalysisRepository analysisRepository;
    private final WorkItemSourceRepository workItemSourceRepository;
    private final SpecificationItemRepository itemRepository;
    private final ObjectMapper objectMapper;
    private final SpecificationItemMetricsCalculator metricsCalculator;
    private final JiraWorkItemExtractor jiraExtractor;
    private final AzureWorkItemExtractor azureExtractor;

    @Async
    @Transactional
    public void processAnalysis(UUID analysisId) {
        log.info("Starting processing for analysis: {}", analysisId);

        SpecificationAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("SpecificationAnalysis", analysisId));

        try {
            List<WorkItemSource> sources = workItemSourceRepository.findByDatasourceId(analysis.getDatasourceId());
            log.info("Found {} raw items to process", sources.size());

            // Build the replacement item list BEFORE deleting the existing ones, so a
            // per-item processing failure (JSON/mapping error, NPE, etc.) can't leave
            // the analysis with its old items deleted and nothing to replace them —
            // that used to be silently swallowed by the catch block below, making the
            // "failed" analysis lose all of its previously-processed items for good.
            List<UUID> processedIds = new ArrayList<>();
            List<SpecificationItem> items = sources.stream()
                    .map(source -> {
                        SpecificationItem item = processItem(source, analysis);
                        if (Objects.nonNull(item)) {
                            processedIds.add(source.getId());
                        }
                        return item;
                    })
                    .filter(Objects::nonNull)
                    .toList();

            itemRepository.deleteByAnalysisId(analysisId);
            itemRepository.saveAll(items);

            if (!processedIds.isEmpty()) {
                workItemSourceRepository.markAllClean(processedIds);
            }

            analysis.setTotalIssues(items.size());
            analysis.setActiveIssues((int) items.stream().filter(i -> !"DONE".equals(i.getPhase())).count());
            analysis.setLastReanalysisAt(Instant.now());
            analysis.setStatus(AnalysisStatus.IDLE);

            if (Objects.nonNull(analysis.getSchedulerConfig())
                    && Boolean.TRUE.equals(analysis.getSchedulerConfig().getEnabled())
                    && Objects.nonNull(analysis.getSchedulerConfig().getSyncIntervalMinutes())) {
                int intervalMinutes = analysis.getSchedulerConfig().getSyncIntervalMinutes();
                analysis.setNextSyncAt(Instant.now().plusSeconds(intervalMinutes * 60L));
            }

            analysisRepository.save(analysis);

            log.info("Processing complete. Saved {} items.", items.size());

        } catch (RuntimeException e) {
            log.error("Processing failed", e);
            analysis.setStatus(AnalysisStatus.FAILED);
            analysis.setLastError("Processing failed: " + org.apache.commons.lang3.StringUtils.defaultIfBlank(
                    e.getMessage(), e.getClass().getSimpleName() + " (see server logs for details)"));
            analysisRepository.save(analysis);
        }
    }

    private SpecificationItem processItem(WorkItemSource source, SpecificationAnalysis analysis) {
        try {
            Map<String, Object> data = objectMapper.readValue(source.getJsonPayload(),
                    new TypeReference<Map<String, Object>>() {
                    });

            // Detect provider and select appropriate extractor
            WorkItemExtractor extractor = detectExtractor(data);

            // Extract all fields using the strategy
            String key = extractor.extractKey(data, source.getExternalKey());
            String projectKey = extractor.extractProjectKey(data, key);
            String title = extractor.extractTitle(data);
            String type = extractor.extractType(data);
            String state = extractor.extractState(data);
            String assignee = extractor.extractAssignee(data);
            Double points = extractor.extractPoints(data);
            String webUrl = extractor.extractWebUrl(data);
            String priority = extractor.extractPriority(data);
            Instant createdAt = extractor.extractCreatedAt(data, source.getFetchedAt());
            Instant resolvedAt = extractor.extractResolvedAt(data);

            // Extract new fields
            String sprintId = extractor.extractSprintId(data);
            String sprintName = extractor.extractSprintName(data);
            String reporter = extractor.extractReporter(data);
            List<String> labels = extractor.extractLabels(data);
            String labelsJson = labels.isEmpty() ? null : toJson(labels);

            SpecificationItem item = SpecificationItem.builder()
                    .analysisId(analysis.getId())
                    .externalId(source.getExternalId())
                    .key(key)
                    .projectKey(projectKey)
                    .title(title)
                    .type(type)
                    .state(state)
                    .assignee(assignee)
                    .storyPoints(points)
                    .createdAt(createdAt)
                    .updatedAt(source.getSourceUpdatedAt())
                    .resolvedAt(resolvedAt)
                    .webUrl(webUrl)
                    .priority(priority)
                    .sprintId(sprintId)
                    .sprintName(sprintName)
                    .reporter(reporter)
                    .labels(labelsJson)
                    .build();

            mapPhase(item, analysis);

            List<WorkItemExtractor.StateTransition> extractorStateHistory = extractor.extractStateHistory(data);

            // Convert to metrics calculator format
            List<SpecificationItemMetricsCalculator.StateTransition> stateHistory = extractorStateHistory.stream()
                    .map(st -> new SpecificationItemMetricsCalculator.StateTransition(st.timestamp(), st.fromState(),
                            st.toState()))
                    .toList();

            SpecificationItemMetricsCalculator.SpecificationItemMetrics metrics = metricsCalculator
                    .calculate(stateHistory, analysis, type, createdAt, resolvedAt);

            item.setCycleTimeDays(metrics.cycleTimeDays());
            item.setLeadTimeDays(metrics.leadTimeDays());
            item.setTimeInBacklogDays(metrics.timeInBacklogDays());
            item.setTimeInProgressDays(metrics.timeInProgressDays());
            item.setFirstInProgressAt(metrics.firstInProgressAt());
            item.setRegressionCount(metrics.regressionCount());
            item.setDefect(metrics.isDefect());
            item.setReactionTimeDays(metrics.reactionTimeDays());
            if (MapUtils.isNotEmpty(metrics.subPhaseTimes())) {
                item.setTimeInSubPhasesJson(toJson(metrics.subPhaseTimes()));
            }

            return item;

        } catch (JacksonException e) {
            log.error("Failed to parse JSON for source {}", source.getId(), e);
            return null;
        }
    }

    /**
     * Detects the provider from JSON structure and returns appropriate extractor.
     */
    private WorkItemExtractor detectExtractor(Map<String, Object> data) {
        if (JiraWorkItemExtractor.isJiraData(data)) {
            return jiraExtractor;
        }
        if (AzureWorkItemExtractor.isAzureData(data)) {
            return azureExtractor;
        }
        // Default to Jira as fallback
        log.debug("Could not detect provider, defaulting to Jira extractor");
        return jiraExtractor;
    }

    private void mapPhase(SpecificationItem item, SpecificationAnalysis analysis) {
        String state = item.getState();
        if (Objects.isNull(state)) {
            item.setPhase("UNKNOWN");
            return;
        }

        if (containsState(analysis.getDoneStatuses(), state)) {
            item.setPhase("DONE");
            return;
        }

        if (isInPhase(analysis.getInProgressPhases(), state)) {
            item.setPhase("IN_PROGRESS");
            return;
        }

        if (isInPhase(analysis.getBacklogPhases(), state)) {
            item.setPhase("BACKLOG");
            return;
        }

        if (isInPhase(analysis.getTodoPhases(), state)) {
            item.setPhase("TODO");
            return;
        }

        item.setPhase("UNKNOWN");
    }

    private boolean containsState(List<String> statuses, String state) {
        if (Objects.isNull(statuses))
            return false;
        return statuses.stream().anyMatch(s -> s.equalsIgnoreCase(state));
    }

    private boolean isInPhase(List<PhaseConfig> phases, String state) {
        if (Objects.isNull(phases))
            return false;
        return phases.stream()
                .anyMatch(
                        p -> containsState(p.getActiveStatuses(), state) || containsState(p.getWaitStatuses(), state));
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JacksonException e) {
            log.warn("Failed to serialize to JSON", e);
            return null;
        }
    }
}
