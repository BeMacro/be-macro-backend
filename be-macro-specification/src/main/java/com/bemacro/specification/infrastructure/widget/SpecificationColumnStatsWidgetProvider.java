package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.PhaseConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

import static com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;

/**
 * Table widget that displays per-column (state) statistics including item count,
 * average dwell time, and WIP limit from phase configuration.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationColumnStatsWidgetProvider extends AbstractSpecificationWidgetProvider<TableWidgetData> {

    private static final String BACKLOG_PHASE = "BACKLOG";
    private static final String IN_PROGRESS_PHASE = "IN_PROGRESS";

    public SpecificationColumnStatsWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.COLUMN_STATS;
    }

    @Override
    public TableWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);
        SpecificationAnalysis analysis = getAnalysis(request.getAnalysisId());

        // Build a map of state -> phase name from PhaseConfig for WIP limit lookup
        Map<String, String> stateToPhaseConfigName = new LinkedHashMap<>();
        if (analysis.getPhases() != null) {
            for (PhaseConfig phase : analysis.getPhases()) {
                for (String status : phase.getAllStatuses()) {
                    stateToPhaseConfigName.put(status.toLowerCase(), phase.getName());
                }
            }
        }

        // Group items by state
        Map<String, List<SpecificationItem>> itemsByState = items.stream()
                .filter(item -> item.getState() != null)
                .collect(Collectors.groupingBy(
                        SpecificationItem::getState,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<Map<String, Object>> rows = new ArrayList<>();

        itemsByState.forEach((state, stateItems) -> {
            int itemCount = stateItems.size();

            // Determine avg dwell time based on phase
            double avgDwellTimeDays = calculateAvgDwellTime(stateItems);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("column", state);
            row.put("itemCount", itemCount);
            row.put("avgDwellTimeDays", Math.round(avgDwellTimeDays * 100.0) / 100.0);

            // Look up phase config name for WIP limit context
            String phaseConfigName = stateToPhaseConfigName.get(state.toLowerCase());
            row.put("wipLimit", phaseConfigName != null ? phaseConfigName : "-");

            rows.add(row);
        });

        // Sort by item count descending
        rows.sort((a, b) -> Integer.compare(
                ((Number) b.get("itemCount")).intValue(),
                ((Number) a.get("itemCount")).intValue()
        ));

        log.debug("ColumnStats: analysisId={}, states={}", request.getAnalysisId(), rows.size());

        return TableWidgetData.builder()
                .rows(rows)
                .total(rows.size())
                .columns(getColumns())
                .build();
    }

    private double calculateAvgDwellTime(List<SpecificationItem> stateItems) {
        // Use timeInBacklogDays for BACKLOG items, timeInProgressDays for IN_PROGRESS items
        // Fallback to timeInProgressDays if phase is not clearly backlog
        List<Double> dwellTimes = stateItems.stream()
                .map(item -> {
                    if (BACKLOG_PHASE.equalsIgnoreCase(item.getPhase())) {
                        return item.getTimeInBacklogDays();
                    } else {
                        return item.getTimeInProgressDays();
                    }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return stats.calculateMean(dwellTimes);
    }

    private List<ColumnDef> getColumns() {
        return List.of(
                column("column", "Column", true),
                column("itemCount", "Item Count", true),
                column("avgDwellTimeDays", "Avg Dwell Time (days)", true),
                column("wipLimit", "Phase", false)
        );
    }

    private ColumnDef column(String key, String title, boolean sortable) {
        return ColumnDef.builder()
                .key(key)
                .dataIndex(key)
                .title(title)
                .sorter(sortable)
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.COLUMN_STATS.getFullType())
                .title(SpecificationWidgetType.COLUMN_STATS.getTitle())
                .description(SpecificationWidgetType.COLUMN_STATS.getDescription())
                .visualizationType("TABLE")
                .build();
    }
}
