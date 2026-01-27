package com.bemacro.widget.service;

import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.WidgetData;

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
     * @return Metadata describing this widget for the Frontend.
     */
    WidgetMetadata getMetadata();
}
