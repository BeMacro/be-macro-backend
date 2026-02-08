package com.bemacro.server.adapter;

import com.bemacro.git.application.port.output.ScmIntegrationPort;
import com.bemacro.integration.core.adapter.IntegrationSourceCodeManagementAdapter;
import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Adapter for source code only: commits, PRs, repos, organizations.
 * Fulfills {@link ScmIntegrationPort} by delegating to {@link IntegrationSourceCodeManagementAdapter}
 * per platform. Integration holds no settings; it only fetches data via endpoints and pagination.
 * Supports multiple repositories/organizations under a single development analysis.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScmIntegrationAdapter implements ScmIntegrationPort {

    private final Map<String, IntegrationSourceCodeManagementAdapter> scmAdapters;

    @Override
    public List<CommitResponse> fetchCommits(String token, String platform, String owner, String repo,
                                              Instant since, Instant until) {
        IntegrationSourceCodeManagementAdapter adapter = getScmAdapter(platform);
        if (adapter == null) return new ArrayList<>();
        return adapter.fetchCommits(token, owner, repo, since, until);
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String platform, String owner, String repo,
                                                        String state) {
        IntegrationSourceCodeManagementAdapter adapter = getScmAdapter(platform);
        if (adapter == null) return new ArrayList<>();
        return adapter.fetchPullRequests(token, owner, repo, state);
    }

    @Override
    public List<OrganizationResponse> listOrganizations(String token, String platform) {
        IntegrationSourceCodeManagementAdapter adapter = getScmAdapter(platform);
        if (adapter == null) return new ArrayList<>();
        return adapter.listOrganizations(token);
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String platform, String organization, boolean isPersonal) {
        IntegrationSourceCodeManagementAdapter adapter = getScmAdapter(platform);
        if (adapter == null) return new ArrayList<>();
        return adapter.listRepositories(token, organization, isPersonal);
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token, String platform) {
        IntegrationSourceCodeManagementAdapter adapter = getScmAdapter(platform);
        if (adapter == null) return new ArrayList<>();
        return adapter.listAccessibleRepositories(token);
    }

    private IntegrationSourceCodeManagementAdapter getScmAdapter(String platform) {
        String key = toAdapterKey(platform);
        IntegrationSourceCodeManagementAdapter adapter = scmAdapters.get(key);
        if (adapter == null) {
            log.warn("No SCM adapter for platform: {} (key: {})", platform, key);
        }
        return adapter;
    }

    private static String toAdapterKey(String platform) {
        if (platform == null) return null;
        return switch (platform.toUpperCase()) {
            case "AZURE_DEVOPS" -> "azure";
            default -> platform.toLowerCase();
        };
    }
}
