package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.domain.entity.BaseBottleneckDetectionResult;
import com.bemacro.bottleneck.application.port.output.BottleneckResultRepository;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.service.BaseWidgetProvider;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class SeveritySummaryWidgetProvider extends BaseWidgetProvider<TableWidgetData, BottleneckWidgetRequest> {

    private final BottleneckResultRepository<BaseBottleneckDetectionResult> repository;

    public SeveritySummaryWidgetProvider(BottleneckResultRepository<BaseBottleneckDetectionResult> repository) {
        this.repository = repository;
    }

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY;
    }

    @Override
    public Class<BottleneckWidgetRequest> getRequestClass() {
        return BottleneckWidgetRequest.class;
    }

    @Override
    public TableWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);
        List<BaseBottleneckDetectionResult> results = repository.findByAnalysisIdAndDateRange(
                request.getAnalysisId(),
                toStartOfDayUtc(request.getDateRange().getStartDate()),
                toEndOfDayUtc(request.getDateRange().getEndDate()));
        Map<String, Long> summary = results.stream()
                .collect(Collectors.groupingBy(result -> String.valueOf(result.getSeverity()), Collectors.counting()));
        List<Map<String, Object>> rows = summary.entrySet().stream()
                .map(entry -> Map.of("severity", entry.getKey(), "count", (Object) entry.getValue()))
                .toList();
        return TableWidgetData.builder()
                .rows(rows)
                .total(rows.size())
                .columns(List.of(buildColumnDef("severity", "Severity"), buildColumnDef("count", "Count")))
                .build();
    }
}
