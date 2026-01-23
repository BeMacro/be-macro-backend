package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.common.filter.BaseFilterRequest;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;
import java.util.UUID;

/**
 * Filter request for DevelopmentAnalysis queries.
 * Extends BaseFilterRequest for pagination and sorting.
 * Follows be-macro project best practices.
 *
 * @author Omer Karabas
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DevelopmentAnalysisFilterRequest extends BaseFilterRequest {

    /**
     * Filter by platform (GITHUB, GITLAB, etc.)
     */
    private List<SCMPlatform> platforms;

    /**
     * Filter by status (PENDING, RUNNING, FINISHED, etc.)
     */
    private List<AnalysisStatus> statuses;

    /**
     * Filter by scheduler enabled state
     * null = no filter, true = enabled only, false = disabled only
     */
    private Boolean schedulerEnabled;

    /**
     * Search in name and repositoryFullName (case-insensitive partial match)
     */
    private String search;

    /**
     * Filter by datasource ID
     */
    private UUID datasourceId;

    /**
     * Filter by organization name
     */
    private String organization;

    public DevelopmentAnalysisFilterRequest() {
        // Default sort by createdAt DESC
        setSortBy("createdAt");
        setSortDirection("DESC");
    }

    public boolean hasPlatforms() {
        return platforms != null && !platforms.isEmpty();
    }

    public boolean hasStatuses() {
        return statuses != null && !statuses.isEmpty();
    }

    public boolean hasSearch() {
        return search != null && !search.isBlank();
    }

    public boolean hasDatasourceId() {
        return datasourceId != null;
    }

    public boolean hasOrganization() {
        return organization != null && !organization.isBlank();
    }
}
