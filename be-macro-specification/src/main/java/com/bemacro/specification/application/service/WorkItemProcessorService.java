package com.bemacro.specification.application.service;

import com.bemacro.domain.entity.WorkItemSource;
import com.bemacro.integration.core.presentation.model.specification.WorkItem;
import com.bemacro.specification.domain.entity.PhaseConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.domain.repository.WorkItemSourceRepository;
import com.bemacro.specification.model.enums.AnalysisStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkItemProcessorService {

    private final SpecificationAnalysisRepository analysisRepository;
    private final WorkItemSourceRepository workItemSourceRepository;
    private final SpecificationItemRepository itemRepository;
    private final ObjectMapper objectMapper;
    private final SpecificationItemMetricsCalculator metricsCalculator;

    @Async
    @Transactional
    public void processAnalysis(UUID analysisId) {
        log.info("Starting processing for analysis: {}", analysisId);

        SpecificationAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found"));

        try {
            // 1. Get raw sources
            List<WorkItemSource> sources = workItemSourceRepository.findByDatasourceId(analysis.getDatasourceId());
            log.info("Found {} raw items to process", sources.size());

            // 2. Clear existing items (full refresh for now)
            itemRepository.deleteByAnalysisId(analysisId);

            // 3. Process each item
            List<SpecificationItem> items = sources.stream()
                    .map(source -> processItem(source, analysis))
                    .filter(item -> item != null)
                    .collect(Collectors.toList());

            itemRepository.saveAll(items);

            // 4. Update Analysis Stats
            analysis.setTotalIssues(items.size());
            analysis.setActiveIssues((int) items.stream().filter(i -> !"DONE".equals(i.getPhase())).count());
            analysis.setLastReanalysisAt(Instant.now());
            analysis.setStatus(AnalysisStatus.IDLE); // Back to IDLE

            // 5. Set nextSyncAt so the central scheduler can pick this analysis up for periodic sync
            if (analysis.getSchedulerConfig() != null
                    && Boolean.TRUE.equals(analysis.getSchedulerConfig().getEnabled())
                    && analysis.getSchedulerConfig().getSyncIntervalMinutes() != null) {
                int intervalMinutes = analysis.getSchedulerConfig().getSyncIntervalMinutes();
                analysis.setNextSyncAt(Instant.now().plusSeconds(intervalMinutes * 60L));
            }

            analysisRepository.save(analysis);

            log.info("Processing complete. Saved {} items.", items.size());

        } catch (Exception e) {
            log.error("Processing failed", e);
            analysis.setStatus(AnalysisStatus.FAILED); // Or some WARNING state
            analysis.setLastError("Processing failed: " + e.getMessage());
            analysisRepository.save(analysis);
        }
    }

    private SpecificationItem processItem(WorkItemSource source, SpecificationAnalysis analysis) {
        try {
            // Deserialize raw JSON (assuming it matches the structure stored by Collector)
            // Note: Collector stores 'rawJsonPayload' which is likely the
            // integration-specific JSON.
            // But WorkItemSource also has 'jsonPayload'.
            // Ideally we should have stored the normalized WorkItem JSON or have a way to
            // re-normalize.
            // For this implementation, I will try to parse it as a Map and extract common
            // fields using heuristics if strictly typed WorkItem fails.

            // Assuming the collector stored the 'WorkItem' serialization or the provider's
            // raw JSON.
            // If it is provider's raw JSON, we might need the Adapter to parse it again...
            // which is inefficient.
            // Let's assume for now that we can extract basic fields from the JSON.

            Map<String, Object> data = objectMapper.readValue(source.getJsonPayload(),
                    new TypeReference<Map<String, Object>>() {
                    });

            // Extract fields (Case-insensitive lookup helpers would be good, but keeping it
            // simple)
            String key = (String) data.getOrDefault("key", source.getExternalKey());
            String projectKey = extractProjectKey(data, key);
            String title = extractTitle(data);
            String type = extractType(data);
            String state = extractState(data);
            String assignee = extractAssignee(data);
            Double points = extractPoints(data);

            // Extract additional fields
            String webUrl = extractWebUrl(data);
            String priority = extractPriority(data);
            Instant createdAt = extractCreatedAt(data, source.getFetchedAt());
            Instant resolvedAt = extractResolvedAt(data);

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
                    .build();

            // Map Phase
            mapPhase(item, analysis);

            // Extract state history and calculate metrics
            List<SpecificationItemMetricsCalculator.StateTransition> stateHistory =
                    extractStateHistory(data, analysis);

            SpecificationItemMetricsCalculator.SpecificationItemMetrics metrics =
                    metricsCalculator.calculate(stateHistory, analysis, type, createdAt, resolvedAt);

            // Apply calculated metrics
            item.setCycleTimeDays(metrics.cycleTimeDays());
            item.setLeadTimeDays(metrics.leadTimeDays());
            item.setTimeInBacklogDays(metrics.timeInBacklogDays());
            item.setTimeInProgressDays(metrics.timeInProgressDays());
            item.setFirstInProgressAt(metrics.firstInProgressAt());
            item.setRegressionCount(metrics.regressionCount());
            item.setDefect(metrics.isDefect());

            return item;

        } catch (JsonProcessingException e) {
            log.error("Failed to parse JSON for source {}", source.getId(), e);
            return null;
        }
    }

    private void mapPhase(SpecificationItem item, SpecificationAnalysis analysis) {
        String state = item.getState();
        if (state == null) {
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

        item.setPhase("UNKNOWN");
    }

    private boolean containsState(List<String> statuses, String state) {
        if (statuses == null)
            return false;
        return statuses.stream().anyMatch(s -> s.equalsIgnoreCase(state));
    }

    private boolean isInPhase(List<PhaseConfig> phases, String state) {
        if (phases == null)
            return false;
        return phases.stream()
                .anyMatch(
                        p -> containsState(p.getActiveStatuses(), state) || containsState(p.getWaitStatuses(), state));
    }

    // Heuristics for field extraction

    /**
     * Extracts project key from work item data.
     * Jira: Extract from key (e.g., "PROJ-123" -> "PROJ")
     * Azure: Extract from fields["System.TeamProject"]
     */
    @SuppressWarnings("unchecked")
    private String extractProjectKey(Map<String, Object> data, String itemKey) {
        // Azure: System.TeamProject field
        if (data.containsKey("fields")) {
            Map<String, Object> fields = (Map<String, Object>) data.get("fields");
            if (fields.containsKey("System.TeamProject")) {
                return (String) fields.get("System.TeamProject");
            }
        }

        // Jira: Extract from key prefix
        if (itemKey != null && itemKey.contains("-")) {
            return itemKey.substring(0, itemKey.lastIndexOf('-'));
        }

        return null;
    }

    private String extractTitle(Map<String, Object> data) {
        if (data.containsKey("fields")) {
            Map<String, Object> fields = (Map<String, Object>) data.get("fields");
            if (fields.containsKey("summary"))
                return (String) fields.get("summary"); // Jira
            if (fields.containsKey("System.Title"))
                return (String) fields.get("System.Title"); // Azure
        }
        return (String) data.getOrDefault("title", "Untitled");
    }

    private String extractType(Map<String, Object> data) {
        if (data.containsKey("fields")) {
            Map<String, Object> fields = (Map<String, Object>) data.get("fields");
            if (fields.containsKey("issuetype")) { // Jira
                Map<String, Object> typeObj = (Map<String, Object>) fields.get("issuetype");
                return (String) typeObj.get("name");
            }
            if (fields.containsKey("System.WorkItemType"))
                return (String) fields.get("System.WorkItemType"); // Azure
        }
        return (String) data.getOrDefault("type", "Unknown");
    }

    private String extractState(Map<String, Object> data) {
        if (data.containsKey("fields")) {
            Map<String, Object> fields = (Map<String, Object>) data.get("fields");
            if (fields.containsKey("status")) { // Jira
                Map<String, Object> statusObj = (Map<String, Object>) fields.get("status");
                return (String) statusObj.get("name");
            }
            if (fields.containsKey("System.State"))
                return (String) fields.get("System.State"); // Azure
        }
        return (String) data.getOrDefault("state", "Unknown");
    }

    private String extractAssignee(Map<String, Object> data) {
        if (data.containsKey("fields")) {
            Map<String, Object> fields = (Map<String, Object>) data.get("fields");
            // Jira
            if (fields.containsKey("assignee")) {
                Object assigneeObj = fields.get("assignee");
                if (assigneeObj instanceof Map) {
                    return (String) ((Map<?, ?>) assigneeObj).get("displayName");
                }
                return String.valueOf(assigneeObj);
            }
            // Azure
            if (fields.containsKey("System.AssignedTo")) {
                Object assignedTo = fields.get("System.AssignedTo");
                if (assignedTo instanceof Map) {
                    return (String) ((Map<?, ?>) assignedTo).get("displayName");
                }
                return String.valueOf(assignedTo);
            }
        }
        return (String) data.getOrDefault("assignee", null);
    }

    private Double extractPoints(Map<String, Object> data) {
        if (data.containsKey("fields")) {
            Map<String, Object> fields = (Map<String, Object>) data.get("fields");

            // Azure
            if (fields.containsKey("Microsoft.VSTS.Scheduling.StoryPoints")) {
                return parseDouble(fields.get("Microsoft.VSTS.Scheduling.StoryPoints"));
            }
            if (fields.containsKey("Microsoft.VSTS.Scheduling.Effort")) {
                return parseDouble(fields.get("Microsoft.VSTS.Scheduling.Effort"));
            }

            // Jira (Common custom fields often vary, checking for 'Story Points' by name is
            // not possible on keys)
            // But sometimes mapped as 'customfield_10002' or similar.
            // For now, we leave Jira points extraction limited.
        }
        return null;
    }

    private Double parseDouble(Object val) {
        if (val == null)
            return null;
        if (val instanceof Number)
            return ((Number) val).doubleValue();
        try {
            return Double.parseDouble(val.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // === State History Extraction ===

    /**
     * Extracts state transition history from raw JSON payload.
     * Supports both Jira (changelog) and Azure DevOps (revisions) formats.
     */
    @SuppressWarnings("unchecked")
    private List<SpecificationItemMetricsCalculator.StateTransition> extractStateHistory(
            Map<String, Object> data, SpecificationAnalysis analysis) {
        List<SpecificationItemMetricsCalculator.StateTransition> transitions = new ArrayList<>();

        // Try Jira changelog format
        if (data.containsKey("changelog")) {
            transitions = extractJiraStateHistory(data);
        }
        // Try Azure revisions format (stored in fields or separate)
        else if (data.containsKey("revisions")) {
            transitions = extractAzureStateHistory(data);
        }

        return transitions;
    }

    /**
     * Extracts state history from Jira changelog format.
     * Jira: changelog.histories[].items[] where field == "status"
     */
    @SuppressWarnings("unchecked")
    private List<SpecificationItemMetricsCalculator.StateTransition> extractJiraStateHistory(
            Map<String, Object> data) {
        List<SpecificationItemMetricsCalculator.StateTransition> transitions = new ArrayList<>();

        try {
            Map<String, Object> changelog = (Map<String, Object>) data.get("changelog");
            if (changelog == null) return transitions;

            List<Map<String, Object>> histories = (List<Map<String, Object>>) changelog.get("histories");
            if (histories == null) return transitions;

            for (Map<String, Object> history : histories) {
                Instant timestamp = parseInstant((String) history.get("created"));
                List<Map<String, Object>> items = (List<Map<String, Object>>) history.get("items");
                if (items == null) continue;

                for (Map<String, Object> item : items) {
                    String field = (String) item.get("field");
                    if ("status".equalsIgnoreCase(field)) {
                        String fromState = (String) item.get("fromString");
                        String toState = (String) item.get("toString");
                        if (timestamp != null && toState != null) {
                            transitions.add(new SpecificationItemMetricsCalculator.StateTransition(
                                    timestamp, fromState, toState));
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract Jira state history", e);
        }

        // Sort by timestamp
        transitions.sort((a, b) -> a.timestamp().compareTo(b.timestamp()));
        return transitions;
    }

    /**
     * Extracts state history from Azure DevOps revisions format.
     * Azure: revisions[].fields["System.State"]
     */
    @SuppressWarnings("unchecked")
    private List<SpecificationItemMetricsCalculator.StateTransition> extractAzureStateHistory(
            Map<String, Object> data) {
        List<SpecificationItemMetricsCalculator.StateTransition> transitions = new ArrayList<>();

        try {
            List<Map<String, Object>> revisions = (List<Map<String, Object>>) data.get("revisions");
            if (revisions == null || revisions.isEmpty()) return transitions;

            String previousState = null;
            for (Map<String, Object> revision : revisions) {
                Map<String, Object> fields = (Map<String, Object>) revision.get("fields");
                if (fields == null) continue;

                String state = (String) fields.get("System.State");
                String changedDate = (String) fields.get("System.ChangedDate");
                Instant timestamp = parseInstant(changedDate);

                if (state != null && timestamp != null && !state.equals(previousState)) {
                    transitions.add(new SpecificationItemMetricsCalculator.StateTransition(
                            timestamp, previousState, state));
                    previousState = state;
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract Azure state history", e);
        }

        return transitions;
    }

    // === Additional Field Extraction ===

    @SuppressWarnings("unchecked")
    private String extractWebUrl(Map<String, Object> data) {
        // Jira
        if (data.containsKey("self")) {
            String self = (String) data.get("self");
            if (self != null && self.contains("/rest/api/")) {
                // Convert API URL to browse URL
                return self.replaceFirst("/rest/api/[^/]+/issue/", "/browse/");
            }
        }
        // Azure
        if (data.containsKey("_links")) {
            Map<String, Object> links = (Map<String, Object>) data.get("_links");
            if (links != null && links.containsKey("html")) {
                Map<String, Object> html = (Map<String, Object>) links.get("html");
                if (html != null) {
                    return (String) html.get("href");
                }
            }
        }
        return (String) data.getOrDefault("url", null);
    }

    @SuppressWarnings("unchecked")
    private String extractPriority(Map<String, Object> data) {
        if (data.containsKey("fields")) {
            Map<String, Object> fields = (Map<String, Object>) data.get("fields");
            // Jira
            if (fields.containsKey("priority")) {
                Object priority = fields.get("priority");
                if (priority instanceof Map) {
                    return (String) ((Map<?, ?>) priority).get("name");
                }
                return String.valueOf(priority);
            }
            // Azure
            if (fields.containsKey("Microsoft.VSTS.Common.Priority")) {
                return String.valueOf(fields.get("Microsoft.VSTS.Common.Priority"));
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Instant extractCreatedAt(Map<String, Object> data, Instant fallback) {
        if (data.containsKey("fields")) {
            Map<String, Object> fields = (Map<String, Object>) data.get("fields");
            // Jira
            if (fields.containsKey("created")) {
                Instant instant = parseInstant((String) fields.get("created"));
                if (instant != null) return instant;
            }
            // Azure
            if (fields.containsKey("System.CreatedDate")) {
                Instant instant = parseInstant((String) fields.get("System.CreatedDate"));
                if (instant != null) return instant;
            }
        }
        return fallback;
    }

    @SuppressWarnings("unchecked")
    private Instant extractResolvedAt(Map<String, Object> data) {
        if (data.containsKey("fields")) {
            Map<String, Object> fields = (Map<String, Object>) data.get("fields");
            // Jira
            if (fields.containsKey("resolutiondate")) {
                return parseInstant((String) fields.get("resolutiondate"));
            }
            // Azure
            if (fields.containsKey("Microsoft.VSTS.Common.ResolvedDate")) {
                return parseInstant((String) fields.get("Microsoft.VSTS.Common.ResolvedDate"));
            }
            if (fields.containsKey("Microsoft.VSTS.Common.ClosedDate")) {
                return parseInstant((String) fields.get("Microsoft.VSTS.Common.ClosedDate"));
            }
        }
        return null;
    }

    private Instant parseInstant(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) return null;
        try {
            return Instant.parse(dateStr);
        } catch (DateTimeParseException e) {
            // Try alternative formats
            try {
                // Jira format: 2024-01-15T10:00:00.000+0000
                if (dateStr.contains("+") && !dateStr.contains("Z")) {
                    dateStr = dateStr.replaceAll("\\+(\\d{2})(\\d{2})$", "+$1:$2");
                }
                return Instant.parse(dateStr);
            } catch (Exception ex) {
                log.trace("Failed to parse date: {}", dateStr);
                return null;
            }
        }
    }
}
