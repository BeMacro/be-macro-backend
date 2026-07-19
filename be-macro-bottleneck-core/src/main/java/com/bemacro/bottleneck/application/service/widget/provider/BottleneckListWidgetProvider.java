package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import com.bemacro.widget.domain.WidgetType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class BottleneckListWidgetProvider extends BaseWidgetProvider<TableWidgetData, BottleneckWidgetRequest> {

    private final StatisticsCalculator stats;
    private final List<BottleneckWidgetDataPort> dataPorts;

    public BottleneckListWidgetProvider(StatisticsCalculator stats, List<BottleneckWidgetDataPort> dataPorts) {
        super(stats);
        this.stats = stats;
        this.dataPorts = dataPorts;
    }

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_LIST;
    }

    @Override
    public Class<BottleneckWidgetRequest> getRequestClass() {
        return BottleneckWidgetRequest.class;
    }

    @Override
    public TableWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);
        BottleneckWidgetDataPort dataPort = resolveDataPort(request.getContextType());

        List<BottleneckResultDto> results = dataPort.getResults(
                request.getAnalysisId(),
                request.getDateRange().getStartDate(),
                request.getDateRange().getEndDate());

        Map<String, BottleneckTypeDefinitionDto> defMap = dataPort.getTypeDefinitions().stream()
                .collect(Collectors.toMap(BottleneckTypeDefinitionDto::getTypeCode, Function.identity(), (a, b) -> a));

        // Group by ruleCode and aggregate
        Map<String, List<BottleneckResultDto>> grouped = results.stream()
                .collect(Collectors.groupingBy(BottleneckResultDto::getRuleCode, LinkedHashMap::new, Collectors.toList()));

        List<Map<String, Object>> rows = grouped.entrySet().stream()
                .map(entry -> {
                    String ruleCode = entry.getKey();
                    List<BottleneckResultDto> ruleResults = entry.getValue();
                    BottleneckResultDto first = ruleResults.getFirst();
                    BottleneckTypeDefinitionDto def = defMap.get(ruleCode);

                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("ruleCode", ruleCode);
                    row.put("severity", first.getSeverity());
                    row.put("title", def != null ? def.getTitle() : ruleCode);
                    row.put("description", first.getRootCauseMessage());
                    row.put("category", def != null ? def.getCategory() : "OTHER");
                    row.put("affectedCount", ruleResults.stream().mapToInt(BottleneckResultDto::getAffectedCount).sum());
                    row.put("subjectType", def != null ? def.getSubjectType() : first.getSubjectType());
                    row.put("detectedAt", first.getDetectedAt() != null ? first.getDetectedAt().toString() : null);
                    return row;
                })
                .toList();

        return TableWidgetData.builder()
                .rows(rows)
                .total(rows.size())
                .columns(List.of(
                        buildColumnDef("ruleCode", "Rule"),
                        buildColumnDef("severity", "Severity"),
                        buildColumnDef("title", "Title"),
                        buildColumnDef("description", "Description"),
                        buildColumnDef("category", "Category"),
                        buildColumnDef("affectedCount", "Affected"),
                        buildColumnDef("subjectType", "Type")))
                .build();
    }

    private BottleneckWidgetDataPort resolveDataPort(String contextType) {
        return dataPorts.stream()
                .filter(port -> port.getContextType().equals(contextType))
                .findFirst()
                .orElse(dataPorts.getFirst());
    }
}
