package com.bemacro.bottleneck.application.dto;

import com.bemacro.bottleneck.domain.valueobject.BottleneckDefinitionCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Contract for a single bottleneck type definition (title, description, category, suggested action).
 * Used by GET /bottleneck/definitions. Data is provided by implementing modules via BottleneckDefinitionProvider.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BottleneckTypeDefinitionDto {

    /** Unique code for the bottleneck type (e.g. NO_REVIEWER, HIGH_CHURN). */
    private String typeCode;

    /** Category for UI grouping. */
    private BottleneckDefinitionCategory category;

    /** Display title (resolved from i18n or static). */
    private String title;

    /** Short description of what this bottleneck means. */
    private String description;

    /** Suggested action to address the bottleneck. */
    private String suggestedAction;

    /** Subject type: PR or COMMIT. */
    private String subjectType;

    /** Optional display order within category. */
    private Integer displayOrder;
}
