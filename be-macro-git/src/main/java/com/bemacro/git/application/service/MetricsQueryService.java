package com.bemacro.git.application.service;

import com.bemacro.git.presentation.request.GetMetricsRequest;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.WidgetRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Metrics widget verisi döndürür. Tarih varsayılanları ve request hazırlama burada yapılır;
 * controller sadece delegasyon yapar.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricsQueryService {

    private final WidgetRegistry widgetRegistry;

    /**
     * Verilen analiz ve widget tipi için metrics verisini döndürür.
     * startDate/endDate null ise son 30 gün kullanılır (find-all ile uyumlu).
     */
    public WidgetData getWidgetData(UUID analysisId, String widgetType,
                                    LocalDate startDate, LocalDate endDate) {
        GetMetricsRequest request = new GetMetricsRequest();
        request.setAnalysisId(analysisId);
        request.setWidgetType(widgetType);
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
        log.info("GET metrics for analysis: {}, widget: {}, range: {} to {}",
                analysisId, widgetType, request.getStartDate(), request.getEndDate());
        return widgetRegistry.getData(request);
    }
}
