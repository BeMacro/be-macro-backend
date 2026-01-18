package com.bemacro.datasource.infrastructure.adapter.git;

import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.git.infrastructure.scheduler.PullRequestSyncScheduler;
import com.bemacro.git.infrastructure.scheduler.PullRequestSyncScheduler.DatasourceInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DatasourceProviderAdapter implements PullRequestSyncScheduler.DatasourceProvider {

    private final DatasourceRepository datasourceRepository;

    @Override
    @Transactional(readOnly = true)
    public List<DatasourceInfo> getActiveDatasources() {
        return datasourceRepository.findAll().stream()
                .filter(ds -> ds.getStatus() != null
                        && ds.getStatus().name().equals("ACTIVE")
                        && ds.getDeletedAt() == null)
                .map(this::mapToInfo)
                .collect(Collectors.toList());
    }

    private DatasourceInfo mapToInfo(Datasource ds) {
        String urlString = ds.getUrl() != null ? ds.getUrl().getValue() : "";
        String owner = null;
        String repo = null;

        if (urlString != null && !urlString.isBlank()) {
            try {
                // Simple parsing for GitHub/GitLab
                // Expected format: https://host/owner/repo or https://host/owner/repo.git
                URI uri = URI.create(urlString);
                String path = uri.getPath();
                if (path.startsWith("/")) {
                    path = path.substring(1);
                }
                if (path.endsWith(".git")) {
                    path = path.substring(0, path.length() - 4);
                }
                String[] parts = path.split("/");
                if (parts.length >= 2) {
                    owner = parts[0];
                    repo = parts[1];
                }
            } catch (Exception e) {
                // Log or ignore, return partially filled info
            }
        }

        return new DatasourceInfo(
                ds.getId(),
                ds.getScmType() != null ? ds.getScmType().name().toLowerCase() : null,
                urlString,
                owner,
                repo,
                null, // ProjectId (GitLab might need this, but for now null)
                owner, // Organization often maps to owner in GitHub
                ds.getCredentialsJson() // Passing JSON as keys
        );
    }
}
