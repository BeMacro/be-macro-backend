package com.bemacro.git.application.service.bottleneck.dto;

import com.bemacro.bottleneck.application.dto.widget.FormulaDisplayData;
import com.bemacro.bottleneck.domain.valueobject.Severity;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Single bottleneck with affected items.
 * Contains both summary info and detailed affected PR/commit list.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BottleneckItem {
    /** Bottleneck type enum for internal use. */
    private BottleneckType type;
    /** Category for grouping in UI. */
    private BottleneckCategory category;
    /** Severity level: CRITICAL, WARNING, INFO. */
    private Severity severity;
    /** Human-readable title from i18n. */
    private String title;
    /** Root cause message describing the issue. */
    private String description;
    /** Suggested action to resolve the bottleneck. */
    private String suggestedAction;
    /** Formula showing threshold vs actual value (e.g., "pickupTimeHours > 24, actual: 48"). */
    private FormulaDisplayData formula;
    /** Number of affected items. */
    private Integer affectedCount;
    /** Subject type: PR or COMMIT. */
    private String subjectType;
    /** List of affected PRs or commits with their details. */
    private List<AffectedItem> affectedItems;
}
