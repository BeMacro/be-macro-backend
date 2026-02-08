package com.bemacro.integration.core.adapter;

import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;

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

    /**
     * Search repositories within an organization or user account.
     * Platform-specific; may fall back to listRepositories when search is not supported.
     */
    List<RepositoryResponse> searchRepositories(String token, String orgId, String query, boolean isPersonal);

    /**
     * Search all repositories accessible with the token.
     * Only supported by some platforms (e.g. GitHub, GitLab); others may return empty list or throw.
     */
    List<RepositoryResponse> searchAccessibleRepositories(String token, String query);

    /**
     * Verify that the token has access to the repository at the given URL.
     */
    RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl);
}
