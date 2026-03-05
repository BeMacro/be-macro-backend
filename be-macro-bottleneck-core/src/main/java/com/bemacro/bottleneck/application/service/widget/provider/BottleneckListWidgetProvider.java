package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.application.service.widget.util.BottleneckAggregator;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.bottleneck.application.service.widget.util.BottleneckAggregator.AggregatedBottleneck;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.VisualizationType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Widget provider for bottleneck list.
 * Shows all detected bottlenecks in a table with severity, title, description, and affected count.
 */
@Component
public class BottleneckListWidgetProvider extends AbstractBottleneckWidgetProvider<TableWidgetData> {

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_LIST;
    }

    @Override
    public TableWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);

        BottleneckWidgetDataPort port = getDataPort(request.getContextType());
        List<BottleneckResultDto> results = fetchResults(request);
        List<BottleneckTypeDefinitionDto> definitions = port.getTypeDefinitions();

        // Create lookup map for definitions
        Map<String, BottleneckTypeDefinitionDto> definitionMap = definitions.stream()
            .collect(Collectors.toMap(
                BottleneckTypeDefinitionDto::getTypeCode,
                Function.identity(),
                (a, b) -> a
            ));

        // Aggregate by ruleCode using utility
        Map<String, AggregatedBottleneck> aggregated = BottleneckAggregator.aggregateByRuleCode(results);

        // Build rows from aggregated data
        List<Map<String, Object>> rows = aggregated.values().stream()
            .map(agg -> {
                BottleneckTypeDefinitionDto def = definitionMap.get(agg.getRuleCode());
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("ruleCode", agg.getRuleCode());
                row.put("severity", agg.getSeverity());
                row.put("title", def != null ? def.getTitle() : agg.getRuleCode());
                row.put("description", agg.getRootCauseMessage());
                row.put("category", def != null ? def.getCategory() : "UNKNOWN");
                row.put("affectedCount", agg.getAffectedCount());
                row.put("subjectType", agg.getSubjectType());
                row.put("detectedAt", agg.getDetectedAt() != null ? agg.getDetectedAt().toString() : null);
                return row;
            })
            .sorted(Comparator
                .comparing((Map<String, Object> m) -> BottleneckAggregator.severityOrder((String) m.get("severity")))
                .thenComparing(m -> (Integer) m.get("affectedCount"), Comparator.reverseOrder()))
            .collect(Collectors.toList());

        // Build column definitions
        List<TableWidgetData.ColumnDef> columns = List.of(
            TableWidgetData.ColumnDef.builder()
                .title("Type")
                .dataIndex("ruleCode")
                .key("ruleCode")
                .build(),
            TableWidgetData.ColumnDef.builder()
                .title("Severity")
                .dataIndex("severity")
                .key("severity")
                .sorter(true)
                .filterOptions(List.of(
                    TableWidgetData.FilterOption.builder().text("Critical").value("CRITICAL").build(),
                    TableWidgetData.FilterOption.builder().text("Warning").value("WARNING").build(),
                    TableWidgetData.FilterOption.builder().text("Info").value("INFO").build()
                ))
                .build(),
            TableWidgetData.ColumnDef.builder()
                .title("Title")
                .dataIndex("title")
                .key("title")
                .build(),
            TableWidgetData.ColumnDef.builder()
                .title("Description")
                .dataIndex("description")
                .key("description")
                .build(),
            TableWidgetData.ColumnDef.builder()
                .title("Category")
                .dataIndex("category")
                .key("category")
                .build(),
            TableWidgetData.ColumnDef.builder()
                .title("Affected")
                .dataIndex("affectedCount")
                .key("affectedCount")
                .sorter(true)
                .build()
        );

        return TableWidgetData.builder()
            .rows(rows)
            .total(rows.size())
            .columns(columns)
            .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
            .type(BottleneckWidgetType.BOTTLENECK_LIST.getFullType())
            .title(BottleneckWidgetType.BOTTLENECK_LIST.getTitle())
            .description(BottleneckWidgetType.BOTTLENECK_LIST.getDescription())
            .visualizationType(VisualizationType.TABLE.getCode())
            .supportsSorting(true)
            .build();
    }
}
