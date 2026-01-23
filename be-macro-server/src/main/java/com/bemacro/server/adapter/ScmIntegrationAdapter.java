package com.bemacro.server.adapter;

import com.bemacro.git.application.port.output.ScmIntegrationPort;
import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.github.application.service.GitHubService;
import com.bemacro.integration.gitlab.application.service.GitLabService;
import com.bemacro.integration.bitbucket.application.service.BitbucketService;
import com.bemacro.integration.azure.application.service.AzureDevOpsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter implementing ScmIntegrationPort for be-macro-git module.
 * Routes requests to appropriate SCM service based on platform.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScmIntegrationAdapter implements ScmIntegrationPort {

    private final GitHubService gitHubService;
    private final GitLabService gitLabService;
    private final BitbucketService bitbucketService;
    private final AzureDevOpsService azureDevOpsService;

    @Override
    public List<CommitResponse> fetchCommits(String token, String platform, String owner, String repo,
                                              Instant since, Instant until) {
        log.debug("Fetching commits for {}/{} from platform: {}", owner, repo, platform);
        
        return switch (platform.toUpperCase()) {
            case "GITHUB" -> gitHubService.listCommits(token, owner, repo, since, until);
            case "GITLAB" -> fetchGitLabCommits(token, owner, repo, since, until);
            case "BITBUCKET" -> fetchBitbucketCommits(token, owner, repo, since, until);
            case "AZURE_DEVOPS" -> fetchAzureCommits(token, owner, repo, since, until);
            default -> {
                log.warn("Unknown platform: {}", platform);
                yield new ArrayList<>();
            }
        };
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String platform, String owner, String repo,
                                                        String state) {
        log.debug("Fetching PRs for {}/{} from platform: {}", owner, repo, platform);
        
        return switch (platform.toUpperCase()) {
            case "GITHUB" -> gitHubService.listPullRequests(token, owner, repo, state);
            case "GITLAB" -> fetchGitLabPullRequests(token, owner, repo, state);
            case "BITBUCKET" -> fetchBitbucketPullRequests(token, owner, repo, state);
            case "AZURE_DEVOPS" -> fetchAzurePullRequests(token, owner, repo, state);
            default -> {
                log.warn("Unknown platform: {}", platform);
                yield new ArrayList<>();
            }
        };
    }
    
    // GitLab - placeholder implementations
    private List<CommitResponse> fetchGitLabCommits(String token, String owner, String repo,
                                                     Instant since, Instant until) {
        // TODO: Implement GitLab commit fetching
        log.debug("GitLab commit fetching not yet implemented");
        return new ArrayList<>();
    }
    
    private List<PullRequestResponse> fetchGitLabPullRequests(String token, String owner, String repo, String state) {
        // TODO: Implement GitLab MR fetching
        log.debug("GitLab MR fetching not yet implemented");
        return new ArrayList<>();
    }
    
    // Bitbucket - placeholder implementations
    private List<CommitResponse> fetchBitbucketCommits(String token, String owner, String repo,
                                                        Instant since, Instant until) {
        // TODO: Implement Bitbucket commit fetching
        log.debug("Bitbucket commit fetching not yet implemented");
        return new ArrayList<>();
    }
    
    private List<PullRequestResponse> fetchBitbucketPullRequests(String token, String owner, String repo, String state) {
        // TODO: Implement Bitbucket PR fetching
        log.debug("Bitbucket PR fetching not yet implemented");
        return new ArrayList<>();
    }
    
    // Azure DevOps - placeholder implementations
    private List<CommitResponse> fetchAzureCommits(String token, String owner, String repo,
                                                    Instant since, Instant until) {
        // TODO: Implement Azure DevOps commit fetching
        log.debug("Azure DevOps commit fetching not yet implemented");
        return new ArrayList<>();
    }
    
    private List<PullRequestResponse> fetchAzurePullRequests(String token, String owner, String repo, String state) {
        // TODO: Implement Azure DevOps PR fetching
        log.debug("Azure DevOps PR fetching not yet implemented");
        return new ArrayList<>();
    }

    @Override
    public List<OrganizationResponse> listOrganizations(String token, String platform) {
        log.debug("Listing organizations from platform: {}", platform);
        
        return switch (platform.toUpperCase()) {
            case "GITHUB" -> gitHubService.listOrganizations(token);
            case "GITLAB" -> gitLabService.listGroups(token);
            case "BITBUCKET" -> bitbucketService.listWorkspaces(token);
            case "AZURE_DEVOPS" -> azureDevOpsService.listOrganizations(token);
            default -> {
                log.warn("Unknown platform: {}", platform);
                yield new ArrayList<>();
            }
        };
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String platform, String organization, boolean isPersonal) {
        log.debug("Listing repositories for org: {} from platform: {}", organization, platform);
        
        return switch (platform.toUpperCase()) {
            case "GITHUB" -> gitHubService.listRepositories(token, organization, isPersonal);
            case "GITLAB" -> {
                log.debug("GitLab repository listing not yet implemented");
                yield new ArrayList<>();
            }
            case "BITBUCKET" -> bitbucketService.listRepositories(token, organization, isPersonal);
            case "AZURE_DEVOPS" -> azureDevOpsService.listRepositories(token, organization, isPersonal);
            default -> {
                log.warn("Unknown platform: {}", platform);
                yield new ArrayList<>();
            }
        };
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token, String platform) {
        log.debug("Listing all accessible repositories from platform: {}", platform);
        
        return switch (platform.toUpperCase()) {
            case "GITHUB" -> gitHubService.listAllAccessibleRepositories(token);
            case "GITLAB" -> {
                log.debug("GitLab accessible repository listing not yet implemented");
                yield new ArrayList<>();
            }
            case "BITBUCKET" -> {
                // Bitbucket requires workspace, so not directly accessible
                log.debug("Bitbucket requires workspace for repository listing");
                yield new ArrayList<>();
            }
            case "AZURE_DEVOPS" -> {
                // Azure DevOps requires organization, so not directly accessible
                log.debug("Azure DevOps requires organization for repository listing");
                yield new ArrayList<>();
            }
            default -> {
                log.warn("Unknown platform: {}", platform);
                yield new ArrayList<>();
            }
        };
    }
}
