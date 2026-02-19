package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.response.ComparisonValue;
import com.bemacro.widget.model.response.ScorecardWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scorecard widget showing the percentage of items completed without any regression.
 * First time pass rate = DONE items with regressionCount == 0 / total DONE items.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationFirstTimePassRateWidgetProvider extends AbstractSpecificationWidgetProvider<ScorecardWidgetData> {

    public SpecificationFirstTimePassRateWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.FIRST_TIME_PASS_RATE;
    }

    @Override
    public ScorecardWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        List<SpecificationItem> doneItems = items.stream()
                .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                .toList();

        long totalDone = doneItems.size();
        long noRegressionCount = doneItems.stream()
                .filter(item -> item.getRegressionCount() == null || item.getRegressionCount() == 0)
                .count();

        double passRate = totalDone > 0
                ? Math.round((double) noRegressionCount / totalDone * 10000.0) / 100.0
                : 0.0;

        ComparisonValue value = ComparisonValue.builder()
                .current(passRate)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        String description = String.format("%d of %d items completed without regression",
                noRegressionCount, totalDone);

        log.debug("FirstTimePassRate: analysisId={}, rate={}%, passed={}/{}",
                request.getAnalysisId(), passRate, noRegressionCount, totalDone);

        return ScorecardWidgetData.builder()
                .value(value)
                .suffix("%")
                .description(description)
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.FIRST_TIME_PASS_RATE.getFullType())
                .title(SpecificationWidgetType.FIRST_TIME_PASS_RATE.getTitle())
                .description(SpecificationWidgetType.FIRST_TIME_PASS_RATE.getDescription())
                .visualizationType("METRIC")
                .build();
    }
}
