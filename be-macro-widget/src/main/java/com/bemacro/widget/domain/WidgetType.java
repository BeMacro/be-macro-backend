package com.bemacro.widget.domain;

import com.bemacro.widget.domain.valueobject.VisualizationType;

/**
 * Interface for widget types.
 * Each module should define its own enum implementing this interface.
 */
public interface WidgetType {
    /**
     * @return The technical name/code of the widget.
     */
    String getName();

    /**
     * @return The human-readable title of the widget.
     */
    String getTitle();

    /**
     * @return A brief description of what the widget shows.
     */
    String getDescription();

    /**
     * @return The functional namespace (e.g. GIT, SPECIFICATION, BOTTLENECK).
     */
    String getNamespace();

    /**
     * @return The fully qualified type string (namespace_name).
     */
    String getFullType();

    /**
     * @return The default visualization type for this widget (e.g. CHART, TABLE,
     *         SCORECARD).
     */
    default VisualizationType getVisualizationType() {
        return null;
    }
}
