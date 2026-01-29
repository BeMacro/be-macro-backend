package com.bemacro.git.infrastructure.adapter.persistence.entity;

import com.bemacro.git.domain.entity.PullRequestSyncState.SyncStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "pull_request_sync_state", indexes = {
        @Index(name = "idx_sync_state_analysis", columnList = "development_analysis_id", unique = true),
        @Index(name = "idx_sync_state_status", columnList = "status")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequestSyncStateJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "development_analysis_id", nullable = false, unique = true)
    private UUID developmentAnalysisId;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "last_pr_updated_at")
    private Instant lastPrUpdatedAt;

    @Column(name = "sync_cursor")
    private String syncCursor;

    @Column(name = "status", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private SyncStatus status;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "last_sync_count")
    private Integer lastSyncCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (updatedAt == null) {
            updatedAt = Instant.now();
        }
        if (status == null) {
            status = SyncStatus.IDLE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
