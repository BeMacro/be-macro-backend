package com.bemacro.widgetexport.infrastructure.datafetcher;

import com.bemacro.widget.application.dto.request.PageCriteria;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.WidgetRegistry;
import com.bemacro.widgetexport.application.model.ExportRequest;
import com.bemacro.widgetexport.application.port.output.WidgetDataFetcher;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WidgetRegistryDataFetcher implements WidgetDataFetcher {

    private final WidgetRegistry widgetRegistry;
    private final ObjectMapper objectMapper;

    @Override
    public WidgetData fetchAllData(ExportRequest request) {
        WidgetRequest widgetRequest = buildWidgetRequest(request, Integer.MAX_VALUE);
        log.debug("Fetching all data for widget type: {} with no pagination limit", request.getWidgetType());
        return widgetRegistry.getData(widgetRequest);
    }

    @Override
    public long estimateRowCount(ExportRequest request) {
        // Fetch a small page to get the total count
        WidgetRequest widgetRequest = buildWidgetRequest(request, 1);
        WidgetData data = widgetRegistry.getData(widgetRequest);

        if (data instanceof TableWidgetData tableData) {
            return tableData.getTotal();
        }
        // For chart data, we can't estimate efficiently — assume it fits
        return 0;
    }

    private WidgetRequest buildWidgetRequest(ExportRequest request, int pageSize) {
        Map<String, Object> requestMap = new HashMap<>();
        requestMap.put("widgetType", request.getWidgetType());
        requestMap.put("analysisId", request.getAnalysisId().toString());

        if (request.getDateRange() != null) {
            requestMap.put("dateRange", request.getDateRange());
        }
        if (request.getFilters() != null) {
            requestMap.put("filters", request.getFilters());
        }
        if (request.getSort() != null) {
            requestMap.put("sort", request.getSort());
        }
        if (request.getSearch() != null) {
            requestMap.put("search", request.getSearch());
        }

        requestMap.put("page", PageCriteria.builder()
                .page(0)
                .size(pageSize)
                .build());

        return objectMapper.convertValue(requestMap, WidgetRequest.class);
    }
}
