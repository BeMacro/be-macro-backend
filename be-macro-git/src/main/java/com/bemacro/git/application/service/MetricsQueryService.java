package com.bemacro.git.application.service;

import com.bemacro.git.presentation.request.GetMetricsRequest;
import com.bemacro.widget.domain.SortDirection;
import com.bemacro.widget.model.request.PageCriteria;
import com.bemacro.widget.model.request.SortCriteria;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.WidgetRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/**
 * Metrics widget verisi döndürür. Tarih varsayılanları ve request hazırlama burada yapılır;
 * controller sadece delegasyon yapar. Supports optional pagination and sort for table widgets.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricsQueryService {

    private final WidgetRegistry widgetRegistry;

    /**
     * Verilen analiz ve widget tipi için metrics verisini döndürür.
     * startDate/endDate null ise son 30 gün kullanılır (find-all ile uyumlu).
     * pagePage/pageSize and sortField/sortDirection are passed to the widget (e.g. commit list, PR list).
     */
    public WidgetData getWidgetData(UUID analysisId, String widgetType,
                                    LocalDate startDate, LocalDate endDate,
                                    Integer pagePage, Integer pageSize,
                                    String sortField, String sortDirection,
                                    Map<String, Object> filters) {
        GetMetricsRequest request = new GetMetricsRequest();
        request.setAnalysisId(analysisId);
        request.setWidgetType(widgetType);
        // Auto-set contextType for cross-module widgets (e.g., BOTTLENECK.*)
        // This endpoint is under /development-analyses, so context is always DEVELOPMENT
        request.setContextType("DEVELOPMENT");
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
        if (sortField != null && !sortField.isBlank()) {
            SortDirection dir = SortDirection.DESC;
            if (sortDirection != null && "ASC".equalsIgnoreCase(sortDirection)) {
                dir = SortDirection.ASC;
            }
            request.setSort(SortCriteria.builder().field(sortField.trim()).direction(dir).build());
        }
        if (filters != null && !filters.isEmpty()) {
            request.setFilters(filters);
        }
        log.info("GET metrics for analysis: {}, widget: {}, range: {} to {}",
                analysisId, widgetType, request.getStartDate(), request.getEndDate());
        return widgetRegistry.getData(request);
    }
}
