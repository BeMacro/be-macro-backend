package com.bemacro.specification.application.service.widget;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.specification.application.port.output.SpecificationAnalysisRepository;
import com.bemacro.specification.application.port.output.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.domain.WidgetType;
import org.springframework.stereotype.Component;

@Component
public class SpecificationHealthScoreWidgetProvider extends AbstractSpecificationWidgetProvider<ScorecardWidgetData> {

    public SpecificationHealthScoreWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository,
            StatisticsCalculator stats) {
        super(itemRepository, analysisRepository, stats);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.SPEC_HEALTH_SCORE;
    }

    @Override
    public ScorecardWidgetData getData(SpecificationWidgetRequest request) {
        return ScorecardWidgetData.builder().build();
    }
}
