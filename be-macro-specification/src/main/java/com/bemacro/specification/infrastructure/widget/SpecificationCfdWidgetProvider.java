package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoField;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Area chart widget that renders a Cumulative Flow Diagram (CFD).
 * For each weekly snapshot, counts how many items were in each phase
 * (BACKLOG, IN_PROGRESS, DONE) at that point in time, using
 * createdAt, firstInProgressAt, and resolvedAt timestamps.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationCfdWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    private static final int DEFAULT_DAYS = 90;

    private static final String PHASE_BACKLOG = "Backlog";
    private static final String PHASE_IN_PROGRESS = "In Progress";
    private static final String PHASE_DONE = "Done";

    public SpecificationCfdWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.CFD;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        DateRange dateRange = getEffectiveDateRange(request, DEFAULT_DAYS);
        List<SpecificationItem> items = fetchItemsWithFilters(request);

        LocalDate startDate = dateRange != null ? dateRange.getStartDate() : LocalDate.now().minusDays(DEFAULT_DAYS);
        LocalDate endDate = dateRange != null ? dateRange.getEndDate() : LocalDate.now();

        // Align to week boundaries (Sundays as end-of-week snapshots)
        LocalDate firstSunday = startDate.with(ChronoField.DAY_OF_WEEK, 7);
        if (firstSunday.isBefore(startDate)) {
            firstSunday = firstSunday.plusWeeks(1);
        }

        List<Map<String, Object>> data = new ArrayList<>();

        for (LocalDate snapshotDate = firstSunday; !snapshotDate.isAfter(endDate); snapshotDate = snapshotDate.plusWeeks(1)) {
            Instant snapshotInstant = toEndOfDayUtc(snapshotDate);
            String dateStr = snapshotDate.toString();

            int backlogCount = 0;
            int inProgressCount = 0;
            int doneCount = 0;

            for (SpecificationItem item : items) {
                String phaseAtSnapshot = determinePhaseAtSnapshot(item, snapshotInstant);
                if (phaseAtSnapshot == null) {
                    continue; // Item didn't exist yet
                }

                switch (phaseAtSnapshot) {
                    case PHASE_BACKLOG -> backlogCount++;
                    case PHASE_IN_PROGRESS -> inProgressCount++;
                    case PHASE_DONE -> doneCount++;
                }
            }

            // Add data points for each phase (stacked area)
            Map<String, Object> donePoint = new HashMap<>();
            donePoint.put("date", dateStr);
            donePoint.put("count", doneCount);
            donePoint.put("phase", PHASE_DONE);
            data.add(donePoint);

            Map<String, Object> inProgressPoint = new HashMap<>();
            inProgressPoint.put("date", dateStr);
            inProgressPoint.put("count", inProgressCount);
            inProgressPoint.put("phase", PHASE_IN_PROGRESS);
            data.add(inProgressPoint);

            Map<String, Object> backlogPoint = new HashMap<>();
            backlogPoint.put("date", dateStr);
            backlogPoint.put("count", backlogCount);
            backlogPoint.put("phase", PHASE_BACKLOG);
            data.add(backlogPoint);
        }

        log.debug("CFD: analysisId={}, items={}, snapshots={}",
                request.getAnalysisId(), items.size(), data.size() / 3);

        return ChartWidgetData.builder()
                .data(data)
                .xField("date")
                .yField("count")
                .seriesField("phase")
                .build();
    }

    /**
     * Determines which phase an item was in at a given snapshot time.
     * Returns null if the item hadn't been created yet.
     */
    private String determinePhaseAtSnapshot(SpecificationItem item, Instant snapshotInstant) {
        // Item not yet created
        if (item.getCreatedAt() == null || item.getCreatedAt().isAfter(snapshotInstant)) {
            return null;
        }

        // If resolved before snapshot, it's DONE
        if (item.getResolvedAt() != null && !item.getResolvedAt().isAfter(snapshotInstant)) {
            return PHASE_DONE;
        }

        // If moved to in-progress before snapshot, it's IN_PROGRESS
        if (item.getFirstInProgressAt() != null && !item.getFirstInProgressAt().isAfter(snapshotInstant)) {
            return PHASE_IN_PROGRESS;
        }

        // Otherwise still in BACKLOG
        return PHASE_BACKLOG;
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(SpecificationWidgetRequest request) {
        validateRequest(request);
        List<SpecificationItem> items = fetchItemsWithFilters(request);

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"), col("phase", "Phase"),
                col("state", "State"), col("cycleTimeDays", "Cycle Time (days)"),
                col("createdAt", "Created"), col("resolvedAt", "Resolved"),
                col("assignee", "Assignee")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("phase", item.getPhase());
            row.put("state", item.getState());
            row.put("cycleTimeDays", item.getCycleTimeDays());
            row.put("createdAt", item.getCreatedAt());
            row.put("resolvedAt", item.getResolvedAt());
            row.put("assignee", item.getAssignee());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.CFD.getFullType())
                .title(SpecificationWidgetType.CFD.getTitle())
                .description(SpecificationWidgetType.CFD.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
