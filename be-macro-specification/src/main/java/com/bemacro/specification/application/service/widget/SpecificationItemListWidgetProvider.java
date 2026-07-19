package com.bemacro.specification.application.service.widget;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.application.port.output.SpecificationAnalysisRepository;
import com.bemacro.specification.application.port.output.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

import static com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;

/**
 * Table widget provider for specification items.
 * Supports pagination, sorting, filtering, and view context.
 * <p>
 * The {@code viewContext} filter parameter changes which columns and computed
 * fields are returned, adapting the table to the active dashboard section:
 * <ul>
 *   <li>{@code flow} – Flow/timing columns (cycle time, lead time, dates)</li>
 *   <li>{@code velocity} – Sprint &amp; estimation columns</li>
 *   <li>{@code quality} – Defect/regression columns</li>
 *   <li>{@code issues} – Age/staleness columns</li>
 *   <li>(default) – General-purpose columns</li>
 * </ul>
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationItemListWidgetProvider extends AbstractSpecificationWidgetProvider<TableWidgetData> {

    public SpecificationItemListWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository,
            StatisticsCalculator stats) {
        super(itemRepository, analysisRepository, stats);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.SPECIFICATION_ITEM_LIST;
    }

    @Override
    public TableWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        String viewContext = resolveViewContext(request);

        List<SpecificationItem> items = fetchItems(request);
        items = applyFilters(items, request);
        int totalCount = items.size();
        items = applySorting(items, request);
        items = applyItemPagination(items, request);

        List<Map<String, Object>> rows = items.stream()
                .map(item -> buildRow(item, viewContext))
                .toList();

        log.debug("SpecificationItemList: analysisId={}, viewContext={}, total={}, returned={}",
                request.getAnalysisId(), viewContext, totalCount, rows.size());

        return TableWidgetData.builder()
                .rows(rows)
                .total(totalCount)
                .columns(getColumns(viewContext))
                .build();
    }

    // === View Context ===

    private String resolveViewContext(SpecificationWidgetRequest request) {
        if (request.getFilters() == null) return "default";
        Object ctx = request.getFilters().get("viewContext");
        return ctx != null ? ctx.toString().toLowerCase() : "default";
    }

    private Map<String, Object> buildRow(SpecificationItem item, String viewContext) {
        return switch (viewContext) {
            case "flow" -> buildFlowRow(item);
            case "velocity" -> buildVelocityRow(item);
            case "quality" -> buildQualityRow(item);
            case "issues" -> buildIssuesRow(item);
            default -> itemToRow(item);
        };
    }

    // --- Flow context: time-centric ---
    private Map<String, Object> buildFlowRow(SpecificationItem item) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("key", item.getKey());
        row.put("title", item.getTitle());
        row.put("phase", item.getPhase());
        row.put("state", item.getState());
        row.put("cycleTimeDays", item.getCycleTimeDays());
        row.put("leadTimeDays", item.getLeadTimeDays());
        row.put("assignee", item.getAssignee());
        row.put("createdAt", item.getCreatedAt());
        row.put("resolvedAt", item.getResolvedAt());
        row.put("updatedAt", item.getUpdatedAt());
        row.put("webUrl", item.getWebUrl());
        return row;
    }

    // --- Velocity context: sprint/estimation-centric ---
    private Map<String, Object> buildVelocityRow(SpecificationItem item) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("key", item.getKey());
        row.put("title", item.getTitle());
        row.put("type", item.getType());
        row.put("storyPoints", item.getStoryPoints());
        row.put("state", item.getState());
        row.put("phase", item.getPhase());
        row.put("assignee", item.getAssignee());
        row.put("cycleTimeDays", item.getCycleTimeDays());
        row.put("webUrl", item.getWebUrl());
        return row;
    }

    // --- Quality context: defect/regression-centric ---
    private Map<String, Object> buildQualityRow(SpecificationItem item) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("key", item.getKey());
        row.put("title", item.getTitle());
        row.put("type", item.getType());
        row.put("isDefect", item.isDefect());
        row.put("regressionCount", item.getRegressionCount());
        row.put("state", item.getState());
        row.put("phase", item.getPhase());
        row.put("priority", item.getPriority());
        row.put("assignee", item.getAssignee());
        row.put("webUrl", item.getWebUrl());
        return row;
    }

    // --- Issues context: age/staleness-centric ---
    private Map<String, Object> buildIssuesRow(SpecificationItem item) {
        Instant now = Instant.now();
        long totalDaysOpen = item.getCreatedAt() != null
                ? Duration.between(item.getCreatedAt(), now).toDays() : 0L;
        long daysSinceActivity = item.getUpdatedAt() != null
                ? Duration.between(item.getUpdatedAt(), now).toDays() : 0L;

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("key", item.getKey());
        row.put("title", item.getTitle());
        row.put("state", item.getState());
        row.put("phase", item.getPhase());
        row.put("totalDaysOpen", totalDaysOpen);
        row.put("daysSinceActivity", daysSinceActivity);
        row.put("assignee", item.getAssignee());
        row.put("priority", item.getPriority());
        row.put("webUrl", item.getWebUrl());
        return row;
    }

    // === Columns per view context ===

    private List<ColumnDef> getColumns(String viewContext) {
        return switch (viewContext) {
            case "flow" -> List.of(
                    buildColumnDef("key", "Key"),
                    buildColumnDef("title", "Title"),
                    buildColumnDef("phase", "Phase"),
                    buildColumnDef("state", "State"),
                    buildColumnDef("cycleTimeDays", "Cycle Time (days)"),
                    buildColumnDef("leadTimeDays", "Lead Time (days)"),
                    buildColumnDef("assignee", "Assignee"),
                    buildColumnDef("createdAt", "Created"),
                    buildColumnDef("resolvedAt", "Resolved"),
                    buildColumnDef("updatedAt", "Updated")
            );
            case "velocity" -> List.of(
                    buildColumnDef("key", "Key"),
                    buildColumnDef("title", "Title"),
                    buildColumnDef("type", "Type"),
                    buildColumnDef("storyPoints", "Story Points"),
                    buildColumnDef("state", "State"),
                    buildColumnDef("phase", "Phase"),
                    buildColumnDef("assignee", "Assignee"),
                    buildColumnDef("cycleTimeDays", "Cycle Time (days)")
            );
            case "quality" -> List.of(
                    buildColumnDef("key", "Key"),
                    buildColumnDef("title", "Title"),
                    buildColumnDef("type", "Type"),
                    buildColumnDef("isDefect", "Defect"),
                    buildColumnDef("regressionCount", "Regressions"),
                    buildColumnDef("state", "State"),
                    buildColumnDef("phase", "Phase"),
                    buildColumnDef("priority", "Priority"),
                    buildColumnDef("assignee", "Assignee")
            );
            case "issues" -> List.of(
                    buildColumnDef("key", "Key"),
                    buildColumnDef("title", "Title"),
                    buildColumnDef("state", "State"),
                    buildColumnDef("phase", "Phase"),
                    buildColumnDef("totalDaysOpen", "Days Open"),
                    buildColumnDef("daysSinceActivity", "Days Inactive"),
                    buildColumnDef("assignee", "Assignee"),
                    buildColumnDef("priority", "Priority")
            );
            default -> List.of(
                    buildColumnDef("key", "Key"),
                    buildColumnDef("title", "Title"),
                    buildColumnDef("type", "Type"),
                    buildColumnDef("state", "State"),
                    buildColumnDef("phase", "Phase"),
                    buildColumnDef("assignee", "Assignee"),
                    buildColumnDef("storyPoints", "Story Points"),
                    buildColumnDef("cycleTimeDays", "Cycle Time (days)"),
                    buildColumnDef("leadTimeDays", "Lead Time (days)"),
                    buildColumnDef("isDefect", "Defect"),
                    buildColumnDef("priority", "Priority"),
                    buildColumnDef("regressionCount", "Regressions"),
                    buildColumnDef("createdAt", "Created"),
                    buildColumnDef("updatedAt", "Updated")
            );
        };
    }

}
