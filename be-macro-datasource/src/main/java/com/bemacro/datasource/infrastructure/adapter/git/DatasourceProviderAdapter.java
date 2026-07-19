package com.bemacro.datasource.infrastructure.adapter.git;

import com.bemacro.datasource.application.dto.DatasourceInfo;
import com.bemacro.datasource.application.port.output.DatasourceProvider;
import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.domain.entity.Datasource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import org.apache.commons.lang3.StringUtils;

import java.net.URI;
import java.util.List;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class DatasourceProviderAdapter implements DatasourceProvider {

    private final DatasourceRepository datasourceRepository;

    @Override
    @Transactional(readOnly = true)
    public List<DatasourceInfo> getActiveDatasources() {
        return datasourceRepository.findAllByStatus(
                        com.bemacro.datasource.model.enums.DatasourceStatus.ACTIVE)
                .stream()
                .map(this::mapToInfo)
                .toList();
    }

    private DatasourceInfo mapToInfo(Datasource ds) {
        String urlString = Objects.nonNull(ds.getUrl()) ? ds.getUrl().getValue() : "";
        String owner = null;
        String repo = null;

        if (StringUtils.isNotBlank(urlString)) {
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
            } catch (IllegalArgumentException e) {
                // Ignore, return partially filled info
            }
        }

        return new DatasourceInfo(
                ds.getId(),
                Objects.nonNull(ds.getScmType()) ? ds.getScmType().name().toLowerCase() : null,
                urlString,
                owner,
                repo,
                null, // ProjectId (GitLab might need this, but for now null)
                owner, // Organization often maps to owner in GitHub
                ds.getCredentialsJson() // Passing JSON as keys
        );
    }
}
