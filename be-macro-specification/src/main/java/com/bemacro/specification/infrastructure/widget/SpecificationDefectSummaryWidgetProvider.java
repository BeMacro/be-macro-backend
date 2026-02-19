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
 * Scorecard widget showing defect rate, open bugs, and average resolution time.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationDefectSummaryWidgetProvider extends AbstractSpecificationWidgetProvider<ScorecardWidgetData> {

    public SpecificationDefectSummaryWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.DEFECT_SUMMARY;
    }

    @Override
    public ScorecardWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        long totalItems = items.size();
        long defectCount = items.stream().filter(SpecificationItem::isDefect).count();

        double defectRate = totalItems > 0
                ? Math.round((double) defectCount / totalItems * 10000.0) / 100.0
                : 0.0;

        long openBugs = items.stream()
                .filter(SpecificationItem::isDefect)
                .filter(item -> !"DONE".equalsIgnoreCase(item.getPhase()))
                .count();

        double avgResolutionTime = items.stream()
                .filter(SpecificationItem::isDefect)
                .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getCycleTimeDays() != null)
                .mapToDouble(SpecificationItem::getCycleTimeDays)
                .average()
                .orElse(0.0);

        avgResolutionTime = Math.round(avgResolutionTime * 100.0) / 100.0;

        ComparisonValue value = ComparisonValue.builder()
                .current(defectRate)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        String description = String.format("Open Bugs: %d | Avg Resolution: %.1f days",
                openBugs, avgResolutionTime);

        log.debug("DefectSummary: analysisId={}, defectRate={}%, openBugs={}, avgResolution={}d",
                request.getAnalysisId(), defectRate, openBugs, avgResolutionTime);

        return ScorecardWidgetData.builder()
                .value(value)
                .suffix("%")
                .description(description)
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.DEFECT_SUMMARY.getFullType())
                .title(SpecificationWidgetType.DEFECT_SUMMARY.getTitle())
                .description(SpecificationWidgetType.DEFECT_SUMMARY.getDescription())
                .visualizationType("METRIC")
                .build();
    }
}
