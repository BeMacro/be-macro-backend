package com.bemacro.bottleneck.application.dto.widget;

import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Widget data for displaying a single bottleneck's details.
 * Formula display and metadata only - affected items are fetched via separate widget.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BottleneckDetailWidgetData implements WidgetData {

    /** The bottleneck type code. */
    private String typeCode;

    /** Human-readable title. */
    private String title;

    /** Detailed description of the bottleneck. */
    private String description;

    /** Current severity level (CRITICAL, WARNING, INFO, or OK if not triggered). */
    private String severity;

    /** Formula display showing the rule, actual value, and threshold. */
    private FormulaDisplayData formula;

    /** Suggested action to resolve the bottleneck. */
    private String suggestedAction;

    /** Category of the bottleneck (module-defined). */
    private String category;

    /** Number of affected items (for display - details fetched via AFFECTED_ITEMS widget). */
    private int affectedCount;
}
