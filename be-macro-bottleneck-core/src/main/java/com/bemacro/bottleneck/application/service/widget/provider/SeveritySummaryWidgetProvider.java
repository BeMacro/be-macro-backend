package com.bemacro.bottleneck.application.service.widget.provider;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.domain.entity.BaseBottleneckDetectionResult;
import com.bemacro.bottleneck.application.port.output.BottleneckResultRepository;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
@Service @RequiredArgsConstructor
public class SeveritySummaryWidgetProvider extends BaseWidgetProvider<TableWidgetData, BottleneckWidgetRequest> {
    private final BottleneckResultRepository<BaseBottleneckDetectionResult> repository;
    @Override public WidgetType getType() { return BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY; }
    @Override public Class<BottleneckWidgetRequest> getRequestClass() { return BottleneckWidgetRequest.class; }
    @Override public TableWidgetData getData(BottleneckWidgetRequest r) {
        validateRequest(r);
        List<BaseBottleneckDetectionResult> results = repository.findByAnalysisIdAndDateRange(r.getAnalysisId(), toStartOfDayUtc(r.getDateRange().getStartDate()), toEndOfDayUtc(r.getDateRange().getEndDate()));
        Map<String, Long> summary = results.stream().collect(Collectors.groupingBy(res -> String.valueOf(res.getSeverity()), Collectors.counting()));
        List<Map<String, Object>> rows = summary.entrySet().stream().map(e -> Map.of("severity", e.getKey(), "count", (Object)e.getValue())).toList();
        return TableWidgetData.builder().rows(rows).total(rows.size()).columns(List.of(buildColumnDef("severity", "Severity"), buildColumnDef("count", "Count"))).build();
    }
}
