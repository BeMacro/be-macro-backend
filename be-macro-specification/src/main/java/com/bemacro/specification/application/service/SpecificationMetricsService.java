package com.bemacro.specification.application.service;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.application.port.output.SpecificationItemRepository;
import com.bemacro.specification.model.dto.SpecificationMetricsDto;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.valueobject.SortDirection;
import com.bemacro.widget.application.dto.request.PageCriteria;
import com.bemacro.widget.application.dto.request.SortCriteria;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.WidgetRegistry;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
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
        int defects = (int) items.stream().filter(SpecificationItem::isDefect).count();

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

    /**
     * Widget verisi: request hazırlama serviste, controller sadece delegasyon yapar.
     * Supports date range, pagination, sorting, and filters.
     */
    public WidgetData getWidgetData(UUID analysisId, String widgetType,
                                    LocalDate startDate, LocalDate endDate,
                                    Integer pagePage, Integer pageSize,
                                    String sortField, String sortDirection,
                                    Map<String, Object> filters) {
        return getWidgetData(analysisId, widgetType, startDate, endDate,
                pagePage, pageSize, sortField, sortDirection, filters, null);
    }

    public WidgetData getWidgetData(UUID analysisId, String widgetType,
                                    LocalDate startDate, LocalDate endDate,
                                    Integer pagePage, Integer pageSize,
                                    String sortField, String sortDirection,
                                    Map<String, Object> filters, String subContext) {
        SpecificationWidgetRequest request = new SpecificationWidgetRequest();
        request.setAnalysisId(analysisId);
        request.setWidgetType(widgetType);
        request.setContextType("SPECIFICATION");

        if (StringUtils.isNotBlank(subContext)) {
            request.setSubContext(subContext);
        }

        if (startDate != null) {
            request.setStartDate(startDate);
        }
        if (endDate != null) {
            request.setEndDate(endDate);
        }
        if (request.getDateRange() == null) {
            LocalDate end = endDate != null ? endDate : LocalDate.now();
            LocalDate start = startDate != null ? startDate : end.minusDays(30);
            request.setStartDate(start);
            request.setEndDate(end);
            log.debug("Metrics date range not provided, using default: {} to {}", start, end);
        }
        if (pagePage != null && pageSize != null) {
            request.setPage(PageCriteria.builder().page(pagePage).size(pageSize).build());
        }
        if (StringUtils.isNotBlank(sortField)) {
            SortDirection dir = SortDirection.DESC;
            if (sortDirection != null && "ASC".equalsIgnoreCase(sortDirection)) {
                dir = SortDirection.ASC;
            }
            request.setSort(SortCriteria.builder().field(sortField.trim()).direction(dir).build());
        }
        if (MapUtils.isNotEmpty(filters)) {
            request.setFilters(filters);
        }

        log.info("GET metrics for analysis: {}, widget: {}, subContext: {}, range: {} to {}",
                analysisId, widgetType, subContext, request.getStartDate(), request.getEndDate());
        return widgetRegistry.getData(request);
    }
}
