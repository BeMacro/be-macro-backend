package com.bemacro.bottleneck.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Contract for a single bottleneck type definition (title, description, category, suggested action).
 * Used by GET /bottleneck/definitions. Data is provided by implementing modules via BottleneckDefinitionProvider.
 *
 * This DTO is domain-agnostic - category and subjectType are String to allow any module
 * to define its own values without core knowing domain specifics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BottleneckTypeDefinitionDto {

    /** Unique code for the bottleneck type. */
    private String typeCode;

    /** Base type for top-level filtering (module-defined, e.g. "PR", "COMMIT"). */
    private String baseType;

    /** Category for UI grouping - subcategory under baseType (module-defined). */
    private String category;

    /** Display title (resolved from i18n or static). */
    private String title;

    /** Short description of what this bottleneck means. */
    private String description;

    /** Suggested action to address the bottleneck. */
    private String suggestedAction;

    /** Subject type for categorization (module-defined). */
    private String subjectType;

    /** Optional display order within category. */
    private Integer displayOrder;
}
