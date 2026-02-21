package com.bemacro.dora.domain.entity;

import com.bemacro.dora.model.enums.CicdPlatform;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;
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
public class DoraAnalysis {
    private UUID id;
    private UUID cicdDatasourceId;
    private String name;
    private String description;
    private CicdPlatform cicdPlatform;
    private String projectIdentifier;
    private DoraAnalysisStatus status;
    private Boolean schedulerEnabled;
    private Integer fetchIntervalMinutes;
    private Instant nextSyncAt;
    private Instant lastSyncAt;
    private String lastError;
    private Long totalDeployments;
    private Instant createdAt;
    private Instant updatedAt;
    private String createdBy;

    public void markRunning() {
        this.status = DoraAnalysisStatus.RUNNING;
        this.updatedAt = Instant.now();
    }

    public void markFinished() {
        this.status = DoraAnalysisStatus.IDLE;
        this.lastSyncAt = Instant.now();
        this.lastError = null;
        this.updatedAt = Instant.now();
        if (this.fetchIntervalMinutes != null) {
            this.nextSyncAt = Instant.now().plusSeconds(this.fetchIntervalMinutes * 60L);
        }
    }

    public void markFailed(String error) {
        this.status = DoraAnalysisStatus.FAILED;
        this.lastError = error;
        this.updatedAt = Instant.now();
    }

    public void resetToIdle(String reason) {
        this.status = DoraAnalysisStatus.IDLE;
        this.lastError = reason;
        this.updatedAt = Instant.now();
    }

    public void pause() {
        this.status = DoraAnalysisStatus.PAUSED;
        this.updatedAt = Instant.now();
    }

    public void resume() {
        this.status = DoraAnalysisStatus.IDLE;
        this.nextSyncAt = Instant.now();
        this.updatedAt = Instant.now();
    }
}
