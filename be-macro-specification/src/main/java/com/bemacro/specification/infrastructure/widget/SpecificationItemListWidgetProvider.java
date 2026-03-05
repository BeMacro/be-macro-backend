package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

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
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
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
                .collect(Collectors.toList());

        log.debug("SpecificationItemList: analysisId={}, viewContext={}, total={}, returned={}",
                request.getAnalysisId(), viewContext, totalCount, rows.size());

        return TableWidgetData.builder()
                .rows(rows)
                .total(totalCount)
                .columns(getColumns(viewContext))
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.SPECIFICATION_ITEM_LIST.getFullType())
                .title(SpecificationWidgetType.SPECIFICATION_ITEM_LIST.getTitle())
                .description(SpecificationWidgetType.SPECIFICATION_ITEM_LIST.getDescription())
                .visualizationType("TABLE")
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
                    col("key", "Key"),
                    col("title", "Title"),
                    col("phase", "Phase"),
                    col("state", "State"),
                    col("cycleTimeDays", "Cycle Time (days)"),
                    col("leadTimeDays", "Lead Time (days)"),
                    col("assignee", "Assignee"),
                    col("createdAt", "Created"),
                    col("resolvedAt", "Resolved"),
                    col("updatedAt", "Updated")
            );
            case "velocity" -> List.of(
                    col("key", "Key"),
                    col("title", "Title"),
                    col("type", "Type"),
                    col("storyPoints", "Story Points"),
                    col("state", "State"),
                    col("phase", "Phase"),
                    col("assignee", "Assignee"),
                    col("cycleTimeDays", "Cycle Time (days)")
            );
            case "quality" -> List.of(
                    col("key", "Key"),
                    col("title", "Title"),
                    col("type", "Type"),
                    col("isDefect", "Defect"),
                    col("regressionCount", "Regressions"),
                    col("state", "State"),
                    col("phase", "Phase"),
                    col("priority", "Priority"),
                    col("assignee", "Assignee")
            );
            case "issues" -> List.of(
                    col("key", "Key"),
                    col("title", "Title"),
                    col("state", "State"),
                    col("phase", "Phase"),
                    col("totalDaysOpen", "Days Open"),
                    col("daysSinceActivity", "Days Inactive"),
                    col("assignee", "Assignee"),
                    col("priority", "Priority")
            );
            default -> List.of(
                    col("key", "Key"),
                    col("title", "Title"),
                    col("type", "Type"),
                    col("state", "State"),
                    col("phase", "Phase"),
                    col("assignee", "Assignee"),
                    col("storyPoints", "Story Points"),
                    col("cycleTimeDays", "Cycle Time (days)"),
                    col("leadTimeDays", "Lead Time (days)"),
                    col("isDefect", "Defect"),
                    col("priority", "Priority"),
                    col("regressionCount", "Regressions"),
                    col("createdAt", "Created"),
                    col("updatedAt", "Updated")
            );
        };
    }

}
