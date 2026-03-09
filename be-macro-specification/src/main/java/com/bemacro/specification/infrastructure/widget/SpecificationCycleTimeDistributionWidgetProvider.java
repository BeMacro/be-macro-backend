package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.domain.WidgetType;
import org.springframework.stereotype.Component;

@Component
public class SpecificationCycleTimeDistributionWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    public SpecificationCycleTimeDistributionWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.SPEC_CYCLE_TIME_DISTRIBUTION;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        return ChartWidgetData.builder().build();
    }
}
