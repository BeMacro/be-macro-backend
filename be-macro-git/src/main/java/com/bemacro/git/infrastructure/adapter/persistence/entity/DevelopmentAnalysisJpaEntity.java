package com.bemacro.git.infrastructure.adapter.persistence.entity;

import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.entity.SchedulerConfig;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import com.bemacro.git.infrastructure.adapter.persistence.converter.AnalysisSettingsJsonConverter;
import com.bemacro.git.infrastructure.adapter.persistence.converter.ExclusionConfigJsonConverter;
import com.bemacro.git.infrastructure.adapter.persistence.converter.SchedulerConfigJsonConverter;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for DevelopmentAnalysis.
 * Maps to the 'development_analyses' table with JSONB support for nested objects.
 *
 * @author Ömer Karabaş
 */
@Entity
@Table(name = "development_analyses", indexes = {
        @Index(name = "idx_development_analysis_datasource", columnList = "datasource_id"),
        @Index(name = "idx_development_analysis_status", columnList = "status"),
        @Index(name = "idx_development_analysis_repo", columnList = "repository_full_name"),
        @Index(name = "idx_development_analysis_next_sync", columnList = "next_sync_at")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevelopmentAnalysisJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "platform", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private SCMPlatform platform;

    @Column(name = "organization", length = 255)
    private String organization;

    @Column(name = "repository_full_name", length = 255)
    private String repositoryFullName;

    @Column(name = "repository_url", length = 512)
    private String repositoryUrl;

    @Column(name = "source_displays", length = 4096, columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private String sourceDisplays;

    @Column(name = "status", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private AnalysisStatus status = AnalysisStatus.PENDING;

    /**
     * Analysis settings stored as JSONB.
     */
    @Column(name = "settings", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = AnalysisSettingsJsonConverter.class)
    private AnalysisSettings settings;

    /**
     * Exclusion configuration stored as JSONB.
     */
    @Column(name = "exclusion_config", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = ExclusionConfigJsonConverter.class)
    private ExclusionConfig exclusionConfig;

    /**
     * Scheduler configuration stored as JSONB.
     */
    @Column(name = "scheduler_config", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    @Convert(converter = SchedulerConfigJsonConverter.class)
    private SchedulerConfig schedulerConfig;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "last_reanalysis_at")
    private Instant lastReanalysisAt;

    @Column(name = "next_sync_at")
    private Instant nextSyncAt;

    @Column(name = "total_commits")
    @Builder.Default
    private Integer totalCommits = 0;

    @Column(name = "total_pull_requests")
    @Builder.Default
    private Integer totalPullRequests = 0;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @Column(name = "created_by")
    private String createdBy;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}