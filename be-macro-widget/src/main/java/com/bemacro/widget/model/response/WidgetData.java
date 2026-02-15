package com.bemacro.widget.model.response;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * Marker interface for all widget data responses.
 * Polymorphic serialization ensures the Frontend gets the correct "type" field.
 *
 * Note: Domain-specific widget data types (e.g., BottleneckDetailWidgetData) should
 * be registered via Jackson ObjectMapper configuration in their respective modules.
 */
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = ChartWidgetData.class, name = "CHART"),
    @JsonSubTypes.Type(value = TableWidgetData.class, name = "TABLE"),
    @JsonSubTypes.Type(value = ScorecardWidgetData.class, name = "SCORECARD"),
    @JsonSubTypes.Type(value = CardListWidgetData.class, name = "CARD_LIST"),
    @JsonSubTypes.Type(value = CodeVolumeWidgetData.class, name = "CODE_VOLUME")
})
public interface WidgetData {
    // Marker interface
}
