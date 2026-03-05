package com.bemacro.widgetexport.application.port.output;

import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widgetexport.application.model.ExportRequest;

public interface WidgetDataFetcher {

    /**
     * Fetches all widget data with filters preserved and pagination removed.
     * The returned WidgetData must be TableWidgetData or ChartWidgetData.
     */
    WidgetData fetchAllData(ExportRequest request);

    /**
     * Estimates the total row count for the export without fetching all data.
     * Used to decide between sync/async processing.
     */
    long estimateRowCount(ExportRequest request);
}
