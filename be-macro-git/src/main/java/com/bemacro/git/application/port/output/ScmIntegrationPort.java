package com.bemacro.git.application.port.output;

import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryVerificationResponse;
import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;

import java.util.List;

public interface ScmIntegrationPort {

    TestConnectionResponse testConnection(TestConnectionRequest request);

    List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state);

    List<OrganizationResponse> listOrganizations(String token);

    List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal);

    List<RepositoryResponse> listAccessibleRepositories(String token);

    List<RepositoryResponse> searchRepositories(String token, String orgId, String query, boolean isPersonal);

    List<RepositoryResponse> searchAccessibleRepositories(String token, String query);

    RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl);
}