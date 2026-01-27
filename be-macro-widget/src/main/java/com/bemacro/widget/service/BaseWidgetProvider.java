package com.bemacro.widget.service;

import com.bemacro.widget.math.StatisticsCalculator;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.WidgetData;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Abstract base class that provides common utilities to all widgets.
 * Specifically injects the Statistics Engine.
 */
public abstract class BaseWidgetProvider<T extends WidgetData, R extends WidgetRequest>
        implements WidgetProvider<T, R> {

    @Autowired
    protected StatisticsCalculator stats;

    /**
     * Helper to validate common request fields if needed.
     */
    protected void validateRequest(R request) {
        if (request.getAnalysisId() == null) {
            throw new IllegalArgumentException("Analysis ID is required");
        }
    }
}
