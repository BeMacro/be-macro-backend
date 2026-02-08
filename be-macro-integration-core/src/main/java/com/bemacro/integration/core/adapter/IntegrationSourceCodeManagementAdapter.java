package com.bemacro.integration.core.adapter;

import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;

import java.time.Instant;
import java.util.List;

/**
 * Adapter for source code management (SCM): repos, commits, PRs, organizations.
 * Implemented by integration modules that provide SCM data (e.g. GitHub, GitLab, Bitbucket, Azure Repos).
 * <p>
 * Integration does not hold settings or analysis state; it only uses endpoints and pagination
 * to fetch data. Pagination is handled inside the integration (or adapter) so the caller
 * receives a full list per repository/organization scope.
 * <p>
 * Used by be-macro-git via ScmIntegrationPort (implemented in server), supporting
 * multiple repositories/organizations under a single development analysis.
 */
public interface IntegrationSourceCodeManagementAdapter extends IntegrationAdapter {

    /**
     * Fetch commits from the SCM provider for the given repository and date range.
     */
    List<CommitResponse> fetchCommits(String token, String owner, String repo, Instant since, Instant until);

    /**
     * Fetch pull requests from the SCM provider for the given repository.
     * Integration handles pagination internally and returns the full list for that repo.
     */
    List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state);

    /**
     * List organizations/workspaces accessible with the token.
     */
    List<OrganizationResponse> listOrganizations(String token);

    /**
     * List repositories for an organization (or user when isPersonal is true).
     */
    List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal);

    /**
     * List all repositories accessible with the token (e.g. all orgs + user repos).
     */
    List<RepositoryResponse> listAccessibleRepositories(String token);
}
