package com.bemacro.specification.application.service;

import com.bemacro.domain.entity.WorkItemSource;
import com.bemacro.integration.core.model.specification.WorkItem;
import com.bemacro.specification.domain.entity.PhaseConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.domain.repository.WorkItemSourceRepository;
import com.bemacro.specification.model.enums.AnalysisStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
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
public class WorkItemProcessorService {

    private final SpecificationAnalysisRepository analysisRepository;
    private final WorkItemSourceRepository workItemSourceRepository;
    private final SpecificationItemRepository itemRepository;
    private final ObjectMapper objectMapper;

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
            String title = extractTitle(data);
            String type = extractType(data);
            String state = extractState(data);
            String assignee = extractAssignee(data);
            Double points = extractPoints(data);

            SpecificationItem item = SpecificationItem.builder()
                    .analysisId(analysis.getId())
                    .externalId(source.getExternalId())
                    .key(key)
                    .title(title)
                    .type(type)
                    .state(state)
                    .assignee(assignee)
                    .storyPoints(points)
                    .createdAt(source.getFetchedAt()) // Fallback
                    .updatedAt(source.getSourceUpdatedAt())
                    .build();

            // Map Phase
            mapPhase(item, analysis);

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
}
