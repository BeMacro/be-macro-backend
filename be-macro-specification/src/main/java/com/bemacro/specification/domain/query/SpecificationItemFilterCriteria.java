package com.bemacro.specification.domain.query;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

/**
 * Filter criteria for querying SpecificationItem entities.
 * Used for drill-down and filtered list APIs via be-macro-query JpaSpecification.
 */
@Getter
@Builder
public class SpecificationItemFilterCriteria {

    /** Scope: single specification analysis. */
    private final UUID analysisId;

    /** Filter by mapped phase (BACKLOG, IN_PROGRESS, DONE). */
    private final List<String> phases;

    /** Filter by item type (e.g. Story, Bug, Task). */
    private final List<String> types;

    /** Filter by state (e.g. To Do, In Progress, Done). */
    private final List<String> states;

    /** Filter by defect flag. */
    private final Boolean defectOnly;
}
