package com.bemacro.integration.core.application.port.output;

import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;

import java.util.List;

/**
 * Port for source code management (SCM) integrations.
 * Implemented by: GitHub, GitLab, Bitbucket, Azure Repos.
 */
public interface IntegrationScmPort extends IntegrationPort {

    List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state);

    List<OrganizationResponse> listOrganizations(String token);

    List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal);

    List<RepositoryResponse> listAccessibleRepositories(String token);

    List<RepositoryResponse> searchRepositories(String token, String orgId, String query, boolean isPersonal);

    List<RepositoryResponse> searchAccessibleRepositories(String token, String query);

    RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl);
}
