package com.bemacro.dora.infrastructure.adapter.persistence.entity;

import com.bemacro.dora.model.enums.CicdPlatform;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;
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
@Table(name = "dora_analyses")
public class DoraAnalysisJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "cicd_datasource_id", nullable = false)
    private UUID cicdDatasourceId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "cicd_platform", nullable = false)
    private CicdPlatform cicdPlatform;

    @Column(name = "project_identifier")
    private String projectIdentifier;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DoraAnalysisStatus status;

    @Column(name = "scheduler_enabled")
    private Boolean schedulerEnabled;

    @Column(name = "fetch_interval_minutes")
    private Integer fetchIntervalMinutes;

    @Column(name = "next_sync_at")
    private Instant nextSyncAt;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "total_deployments")
    private Long totalDeployments;

    // TODO: Consider extending BaseEntity for consistent audit fields
@Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private String createdBy;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (updatedAt == null) updatedAt = Instant.now();
        if (status == null) status = DoraAnalysisStatus.PENDING;
        if (schedulerEnabled == null) schedulerEnabled = true;
        if (fetchIntervalMinutes == null) fetchIntervalMinutes = 60;
        if (totalDeployments == null) totalDeployments = 0L;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
