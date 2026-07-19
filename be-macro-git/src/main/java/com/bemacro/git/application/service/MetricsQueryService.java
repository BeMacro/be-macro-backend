package com.bemacro.git.application.service;

import com.bemacro.git.presentation.request.GetMetricsRequest;
import com.bemacro.widget.domain.valueobject.SortDirection;
import com.bemacro.widget.application.dto.request.PageCriteria;
import com.bemacro.widget.application.dto.request.SortCriteria;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.WidgetRegistry;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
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
        return getWidgetData(analysisId, widgetType, startDate, endDate,
                pagePage, pageSize, sortField, sortDirection, filters, null);
    }

    public WidgetData getWidgetData(UUID analysisId, String widgetType,
                                    LocalDate startDate, LocalDate endDate,
                                    Integer pagePage, Integer pageSize,
                                    String sortField, String sortDirection,
                                    Map<String, Object> filters, String subContext) {
        GetMetricsRequest request = new GetMetricsRequest();
        request.setAnalysisId(analysisId);
        request.setWidgetType(widgetType);
        request.setContextType("DEVELOPMENT");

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
