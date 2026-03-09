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

public class BottleneckListWidgetProvider extends BaseWidgetProvider<TableWidgetData, BottleneckWidgetRequest> {

    private final BottleneckResultRepository<BaseBottleneckDetectionResult> repository;

    public BottleneckListWidgetProvider(BottleneckResultRepository<BaseBottleneckDetectionResult> repository) {
        this.repository = repository;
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
        List<BaseBottleneckDetectionResult> results = repository.findByAnalysisIdAndDateRange(
                request.getAnalysisId(),
                toStartOfDayUtc(request.getDateRange().getStartDate()),
                toEndOfDayUtc(request.getDateRange().getEndDate()));
        List<Map<String, Object>> rows = results.stream()
                .map(result -> Map.of("severity", (Object) String.valueOf(result.getSeverity()), "ruleCode", result.getRuleCode()))
                .toList();
        return TableWidgetData.builder()
                .rows(rows)
                .total(rows.size())
                .columns(List.of(buildColumnDef("severity", "Severity"), buildColumnDef("ruleCode", "Rule")))
                .build();
    }
}
