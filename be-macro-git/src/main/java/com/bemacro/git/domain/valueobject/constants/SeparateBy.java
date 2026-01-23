package com.bemacro.git.domain.valueobject.constants;

/**
 * Defines the granularity of separation when AnalysisMode is SEPARATE.
 * 
 * This determines HOW multiple repositories are split into separate analyses.
 * NOT related to Git branches - this is about analysis splitting/grouping.
 * 
 * Only applicable when:
 * - selectionMode = ALL_ACCESSIBLE, or
 * - selectionMode = FILTER_BY_ORG with multiple repos
 *
 * @author Omer Karabas
 */
public enum SeparateBy {

    /**
     * Create one analysis per organization.
     * Each organization's repositories are grouped together.
     * 
     * Example: Token accesses 3 orgs → 3 analyses
     * 
     * Only available for ALL_ACCESSIBLE mode.
     */
    ORGANIZATIONS,

    /**
     * Create one analysis per repository.
     * Each repository gets its own dedicated analysis.
     * 
     * Example: Token accesses 18 repos → 18 analyses
     * 
     * Available for both ALL_ACCESSIBLE and FILTER_BY_ORG modes.
     */
    REPOSITORIES
}
