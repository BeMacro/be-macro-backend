package com.bemacro.dora.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Supported CI/CD platforms for DORA metrics collection.
 */
@Getter
@RequiredArgsConstructor
public enum CicdPlatform {

    GITHUB_ACTIONS("GitHub Actions"),
    GITLAB_CI("GitLab CI/CD"),
    AZURE_PIPELINES("Azure Pipelines"),
    BITBUCKET_PIPELINES("Bitbucket Pipelines"),
    JENKINS("Jenkins");

    private final String displayName;
}
