package com.bemacro.git.application.port.output;

import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;

import java.time.Instant;
import java.util.List;

/**
 * Output port for SCM integration operations.
 * Implemented by adapter in be-macro-server module.
 */
public interface ScmIntegrationPort {
    
    /**
     * Fetch commits from SCM provider.
     */
    List<CommitResponse> fetchCommits(String token, String platform, String owner, String repo,
                                       Instant since, Instant until);
    
    /**
     * Fetch pull requests from SCM provider.
     */
    List<PullRequestResponse> fetchPullRequests(String token, String platform, String owner, String repo,
                                                 String state);

    /**
     * List organizations/workspaces for the token.
     */
    List<OrganizationResponse> listOrganizations(String token, String platform);

    /**
     * List repositories for an organization.
     */
    List<RepositoryResponse> listRepositories(String token, String platform, String organization, boolean isPersonal);

    /**
     * List all accessible repositories for the token.
     */
    List<RepositoryResponse> listAccessibleRepositories(String token, String platform);
}
