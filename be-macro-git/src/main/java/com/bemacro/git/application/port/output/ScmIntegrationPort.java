package com.bemacro.git.application.port.output;

import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;

import java.time.Instant;
import java.util.List;

/**
 * Output port for source code (SCM) data: commits, PRs, repos, organizations.
 * <p>
 * <b>Dependency direction (hexagonal):</b> This port is <i>defined</i> by the core
 * (be-macro-git). The core never calls integration modules directly. The <i>implementor</i>
 * (ScmIntegrationAdapter in be-macro-server) fulfills this contract by delegating to
 * integration services (GitHub, GitLab, etc.). So: core depends only on this interface
 * and on integration-core DTOs; the adapter depends on core (port) and on integration-*.
 * <p>
 * Contract = DTOs from integration-core (e.g. PullRequestResponse, RepositoryResponse).
 * This module maps DTO → entity and persists. Specification/board discovery is
 * separate (SpecificationDiscoveryService, /api/v1/specification-discovery).
 * <p>
 * See: be-macro-docs/architecture/source_code_integration_philosophy.md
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
