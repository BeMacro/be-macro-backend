package com.bemacro.git.application.service.bottleneck.dto;

import com.bemacro.bottleneck.application.dto.widget.FormulaDisplayData;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

/**
 * Represents a bottleneck type that has no issues detected.
 * Contains human-readable title and description.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OkStatus {
    /** Bottleneck type for reference. */
    private BottleneckType type;
    /** Human-readable title (e.g., "No Slow Review Pickup"). */
    private String title;
    /** Description of what was checked. */
    private String description;
    /** Formula showing the threshold that was checked (e.g., "pickupTimeHours > 24"). */
    private FormulaDisplayData formula;
}
