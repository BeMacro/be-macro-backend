package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.SchedulerConfig;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for DevelopmentAnalysis.
 *
 * @author Omer Karabas
 */
@Builder
public record DevelopmentAnalysisDto(
        UUID id,
        UUID datasourceId,
        String name,
        String description,
        String platform,
        String selectionMode,
        String organization,
        String repositoryFullName,
        String repositoryUrl,
        String defaultBranch,
        String status,
        AnalysisSettings settings,
        SchedulerConfig schedulerConfig,
        Instant lastSyncAt,
        Instant lastReanalysisAt,
        Instant nextSyncAt,
        Integer totalCommits,
        Integer totalPullRequests,
        String lastError,
        Instant createdAt,
        Instant updatedAt,
        String createdBy) {
    public static DevelopmentAnalysisDto from(DevelopmentAnalysis entity) {
        return DevelopmentAnalysisDto.builder()
                .id(entity.getId())
                .datasourceId(entity.getDatasourceId())
                .name(entity.getName())
                .description(entity.getDescription())
                .platform(entity.getPlatform().name())
                .selectionMode(entity.getSelectionMode())
                .organization(entity.getOrganization())
                .repositoryFullName(entity.getRepositoryFullName())
                .repositoryUrl(entity.getRepositoryUrl())
                .defaultBranch(entity.getDefaultBranch())
                .status(entity.getStatus().name())
                .settings(entity.getSettings())
                .schedulerConfig(entity.getSchedulerConfig())
                .lastSyncAt(entity.getLastSyncAt())
                .lastReanalysisAt(entity.getLastReanalysisAt())
                .nextSyncAt(entity.getNextSyncAt())
                .totalCommits(entity.getTotalCommits())
                .totalPullRequests(entity.getTotalPullRequests())
                .lastError(entity.getLastError())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .createdBy(entity.getCreatedBy())
                .build();
    }
}
