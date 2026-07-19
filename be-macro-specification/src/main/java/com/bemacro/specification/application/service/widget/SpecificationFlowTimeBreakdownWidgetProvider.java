package com.bemacro.specification.application.service.widget;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.specification.application.port.output.SpecificationAnalysisRepository;
import com.bemacro.specification.application.port.output.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.domain.WidgetType;
import org.springframework.stereotype.Component;

@Component
public class SpecificationFlowTimeBreakdownWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    public SpecificationFlowTimeBreakdownWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository,
            StatisticsCalculator stats) {
        super(itemRepository, analysisRepository, stats);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.SPEC_FLOW_TIME_BREAKDOWN;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        return ChartWidgetData.builder().build();
    }
}
