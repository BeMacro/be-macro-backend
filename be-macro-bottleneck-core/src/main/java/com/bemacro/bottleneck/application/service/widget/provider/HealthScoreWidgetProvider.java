package com.bemacro.bottleneck.application.service.widget.provider;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.domain.entity.BaseBottleneckDetectionResult;
import com.bemacro.bottleneck.application.port.output.BottleneckResultRepository;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
@Service @RequiredArgsConstructor
public class HealthScoreWidgetProvider extends BaseWidgetProvider<ScorecardWidgetData, BottleneckWidgetRequest> {
    private final BottleneckResultRepository<BaseBottleneckDetectionResult> repository;
    @Override public WidgetType getType() { return BottleneckWidgetType.BOTTLENECK_HEALTH_SCORE; }
    @Override public Class<BottleneckWidgetRequest> getRequestClass() { return BottleneckWidgetRequest.class; }
    @Override public ScorecardWidgetData getData(BottleneckWidgetRequest r) {
        validateRequest(r);
        List<BaseBottleneckDetectionResult> results = repository.findByAnalysisIdAndDateRange(r.getAnalysisId(), toStartOfDayUtc(r.getDateRange().getStartDate()), toEndOfDayUtc(r.getDateRange().getEndDate()));
        double score = Math.max(0, 100 - (results.size() * 5.0));
        return ScorecardWidgetData.builder().value(ComparisonValue.builder().current(score).build()).suffix("%").build();
    }
}
