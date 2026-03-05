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

import java.util.*;
import java.util.stream.Collectors;

import static com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;

/**
 * Table widget showing regression analysis grouped by regression count ranges.
 * Displays items with regressionCount > 0, bucketed into ranges: 1, 2, 3, 4+.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationRegressionAnalysisWidgetProvider extends AbstractSpecificationWidgetProvider<TableWidgetData> {

    private static final List<RegressionRange> RANGES = List.of(
            new RegressionRange("1", 1, 1),
            new RegressionRange("2", 2, 2),
            new RegressionRange("3", 3, 3),
            new RegressionRange("4+", 4, Integer.MAX_VALUE)
    );

    public SpecificationRegressionAnalysisWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.REGRESSION_ANALYSIS;
    }

    @Override
    public TableWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter to items with regressions
        List<SpecificationItem> regressionItems = items.stream()
                .filter(item -> item.getRegressionCount() != null && item.getRegressionCount() > 0)
                .toList();

        List<Map<String, Object>> rows = new ArrayList<>();

        for (RegressionRange range : RANGES) {
            List<SpecificationItem> rangeItems = regressionItems.stream()
                    .filter(item -> item.getRegressionCount() >= range.min && item.getRegressionCount() <= range.max)
                    .toList();

            if (rangeItems.isEmpty()) {
                continue;
            }

            double avgCycleTime = rangeItems.stream()
                    .filter(item -> item.getCycleTimeDays() != null)
                    .mapToDouble(SpecificationItem::getCycleTimeDays)
                    .average()
                    .orElse(0.0);

            List<String> itemKeys = rangeItems.stream()
                    .map(SpecificationItem::getKey)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("range", range.label);
            row.put("count", rangeItems.size());
            row.put("avgCycleTime", Math.round(avgCycleTime * 100.0) / 100.0);
            row.put("items", itemKeys);
            rows.add(row);
        }

        log.debug("RegressionAnalysis: analysisId={}, totalWithRegressions={}, ranges={}",
                request.getAnalysisId(), regressionItems.size(), rows.size());

        return TableWidgetData.builder()
                .rows(rows)
                .total(rows.size())
                .columns(getColumns())
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.REGRESSION_ANALYSIS.getFullType())
                .title(SpecificationWidgetType.REGRESSION_ANALYSIS.getTitle())
                .description(SpecificationWidgetType.REGRESSION_ANALYSIS.getDescription())
                .visualizationType("TABLE")
                .build();
    }

    private List<ColumnDef> getColumns() {
        return List.of(
                ColumnDef.builder().key("range").dataIndex("range").title("Regression Range").sorter(true).build(),
                ColumnDef.builder().key("count").dataIndex("count").title("Item Count").sorter(true).build(),
                ColumnDef.builder().key("avgCycleTime").dataIndex("avgCycleTime").title("Avg Cycle Time (days)").sorter(true).build()
        );
    }

    private record RegressionRange(String label, int min, int max) {}
}
