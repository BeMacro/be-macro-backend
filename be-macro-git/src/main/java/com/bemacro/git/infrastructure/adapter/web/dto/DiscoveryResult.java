package com.bemacro.git.infrastructure.adapter.web.dto;

import lombok.Builder;

import java.util.List;
import java.util.UUID;

/**
 * Response DTO for repository discovery endpoint.
 * Returns summary of discovered, created, and skipped repositories.
 */
@Builder
public record DiscoveryResult(
        int totalDiscovered,
        int totalCreated,
        int totalSkipped,
        List<DiscoveredAnalysisSummary> created,
        List<SkippedRepository> skipped
) {
    @Builder
    public record DiscoveredAnalysisSummary(UUID id, String name, String repositoryFullName, String organization) {}

    @Builder
    public record SkippedRepository(String repositoryFullName, String reason) {}
}
