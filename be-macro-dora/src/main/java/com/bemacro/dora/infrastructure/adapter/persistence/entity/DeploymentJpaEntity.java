package com.bemacro.dora.infrastructure.adapter.persistence.entity;

import com.bemacro.dora.model.enums.DeploymentStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "deployments",
       uniqueConstraints = @UniqueConstraint(columnNames = {"dora_analysis_id", "external_id"}))
public class DeploymentJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "dora_analysis_id", nullable = false)
    private UUID doraAnalysisId;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(name = "environment", nullable = false)
    private String environment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DeploymentStatus status;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "commit_sha")
    private String commitSha;

    @Column(name = "pipeline_name")
    private String pipelineName;

    @Column(name = "pipeline_run_id")
    private String pipelineRunId;

    @Column(name = "triggered_by")
    private String triggeredBy;

    @Column(name = "raw_json", columnDefinition = "JSONB")
    private String rawJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (updatedAt == null) updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
