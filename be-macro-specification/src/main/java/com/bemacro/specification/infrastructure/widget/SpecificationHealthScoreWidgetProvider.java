package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.domain.WidgetType;
import org.springframework.stereotype.Component;

@Component
public class SpecificationHealthScoreWidgetProvider extends AbstractSpecificationWidgetProvider<ScorecardWidgetData> {

    public SpecificationHealthScoreWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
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
