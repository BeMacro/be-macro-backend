package com.bemacro.datasource.application.port.output;

import java.util.UUID;

public record DatasourceInfo(
        UUID id,
        String provider,
        String repositoryUrl,
        String owner,
        String repo,
        String projectId,
        String organization,
        String credentialsKey) {
}
