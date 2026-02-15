package com.bemacro.specification.application.service;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.model.dto.SpecificationMetricsDto;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.WidgetRegistry;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SpecificationMetricsService {

    private final SpecificationItemRepository itemRepository;
    private final WidgetRegistry widgetRegistry;

    public SpecificationMetricsService(
            SpecificationItemRepository itemRepository,
            @Lazy WidgetRegistry widgetRegistry) {
        this.itemRepository = itemRepository;
        this.widgetRegistry = widgetRegistry;
    }

    @Transactional(readOnly = true)
    public SpecificationMetricsDto getMetrics(UUID analysisId) {
        List<SpecificationItem> items = itemRepository.findByAnalysisId(analysisId);

        int total = items.size();
        int backlog = (int) items.stream().filter(i -> "BACKLOG".equals(i.getPhase())).count();
        int inProgress = (int) items.stream().filter(i -> "IN_PROGRESS".equals(i.getPhase())).count();
        int done = (int) items.stream().filter(i -> "DONE".equals(i.getPhase())).count();
        int defects = (int) items.stream().filter(SpecificationItem::isDefect).count(); // Needs logic in processor to set isDefect

        Map<String, Integer> byType = items.stream()
                .collect(Collectors.groupingBy(SpecificationItem::getType, Collectors.summingInt(i -> 1)));

        Map<String, Integer> byState = items.stream()
                .collect(Collectors.groupingBy(SpecificationItem::getState, Collectors.summingInt(i -> 1)));

        return SpecificationMetricsDto.builder()
                .totalItems(total)
                .backlogCount(backlog)
                .inProgressCount(inProgress)
                .doneCount(done)
                .defectCount(defects)
                .itemsByType(byType)
                .itemsByState(byState)
                .build();
    }

    /** Widget verisi: request hazırlama serviste, controller sadece delegasyon yapar. */
    public WidgetData getWidgetData(UUID analysisId, String widgetType) {
        SpecificationWidgetRequest request = new SpecificationWidgetRequest();
        request.setAnalysisId(analysisId);
        request.setWidgetType(widgetType);
        // Auto-set contextType for cross-module widgets (e.g., BOTTLENECK.*)
        // This endpoint is under /specification-analyses, so context is always SPECIFICATION
        request.setContextType("SPECIFICATION");
        return widgetRegistry.getData(request);
    }
}
