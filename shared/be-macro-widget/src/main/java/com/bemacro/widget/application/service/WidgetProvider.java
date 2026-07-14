package com.bemacro.widget.application.service;

import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;

/**
 * Common interface for all Widget Providers.
 * Implementing classes will be automatically discovered by the Registry.
 *
 * @param <T> The type of response data (Chart, Table, Metric)
 * @param <R> The type of request (must extend WidgetRequest)
 */
public interface WidgetProvider<T extends WidgetData, R extends WidgetRequest> {

    /**
     * @return The unique type identifier for this widget.
     */
    WidgetType getType();

    /**
     * @return The specific class of the Request object.
     * Used by the Controller to deserialize JSON into the correct Java object.
     */
    Class<R> getRequestClass();

    /**
     * The core logic to fetch and format data.
     *
     * @param request The typed request object
     * @return The formatted widget data
     */
    T getData(R request);

    /**
     * Returns a detail/drill-down table view for this widget's data.
     * When {@code request.getSubContext()} is set, the WidgetRegistry calls this method
     * instead of {@link #getData(WidgetRequest)}, returning a table with individual items.
     * <p>
     * Override this in any widget provider that supports drill-down detail views.
     * By default, returns null (no detail view available).
     *
     * @param request The typed request object (with subContext set)
     * @return TableWidgetData with individual item rows, or null if not supported
     */
    default TableWidgetData getDetailData(R request) {
        return null;
    }

    /**
     * @return true if this widget supports detail/drill-down table views
     */
    default boolean supportsDetail() {
        return false;
    }

    /**
     * @return Metadata describing this widget for the Frontend.
     */
    WidgetMetadata getMetadata();
}
