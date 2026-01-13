package com.bemacro.datasource.domain.entity;

import com.bemacro.datasource.model.enums.HistoryStatus;
import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sync_jobs")
@Getter
@Setter
public class SyncJob extends BaseEntity {

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HistoryStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(length = 2000)
    private String errorMessage;

    @Column(name = "items_processed")
    private Integer itemsProcessed = 0;
}
