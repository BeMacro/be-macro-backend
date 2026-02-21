package com.bemacro.dora.infrastructure.adapter.persistence.entity;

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
@Table(name = "deployment_sync_states")
public class DeploymentSyncStateJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "dora_analysis_id", nullable = false, unique = true)
    private UUID doraAnalysisId;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "last_deployment_at")
    private Instant lastDeploymentAt;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "last_sync_count")
    private Integer lastSyncCount;

    @PrePersist
    protected void onCreate() {
        if (status == null) status = "IDLE";
        if (lastSyncCount == null) lastSyncCount = 0;
    }
}
