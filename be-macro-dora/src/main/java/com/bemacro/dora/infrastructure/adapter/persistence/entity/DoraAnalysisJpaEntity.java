package com.bemacro.dora.infrastructure.adapter.persistence.entity;

import com.bemacro.dora.model.enums.CicdPlatform;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;
import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "dora_analyses")
@AttributeOverride(name = "lastModifiedAt", column = @Column(name = "updated_at"))
public class DoraAnalysisJpaEntity extends BaseEntity {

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
    @Builder.Default
    private DoraAnalysisStatus status = DoraAnalysisStatus.PENDING;

    @Column(name = "scheduler_enabled")
    @Builder.Default
    private Boolean schedulerEnabled = true;

    @Column(name = "fetch_interval_minutes")
    @Builder.Default
    private Integer fetchIntervalMinutes = 60;

    @Column(name = "next_sync_at")
    private Instant nextSyncAt;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "total_deployments")
    @Builder.Default
    private Long totalDeployments = 0L;

    @Column(name = "created_by")
    private String createdBy;
}
