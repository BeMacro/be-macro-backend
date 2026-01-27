package com.bemacro.widget.model.response;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Marker interface for all widget data responses.
 * Polymorphic serialization ensures the Frontend gets the correct "type" field.
 */
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = ChartWidgetData.class, name = "CHART"),
    @JsonSubTypes.Type(value = TableWidgetData.class, name = "TABLE"),
    @JsonSubTypes.Type(value = MetricWidgetData.class, name = "METRIC")
})
public interface WidgetData {
    // Marker interface
}
