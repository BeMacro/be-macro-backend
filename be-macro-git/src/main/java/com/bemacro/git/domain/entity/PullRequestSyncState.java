package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Tracks sync state for incremental PR collection.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequestSyncState {

    private UUID id;
    private UUID developmentAnalysisId;
    private Instant lastSyncAt;
    private Instant lastPrUpdatedAt;
    private String syncCursor;
    private SyncStatus status;
    private String lastError;
    private Integer lastSyncCount;

    public enum SyncStatus {
        IDLE, RUNNING, FAILED
    }
}
