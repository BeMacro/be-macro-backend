package com.bemacro.platform.history.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import com.bemacro.platform.history.domain.enums.HistoryEventType;
import com.bemacro.platform.history.domain.enums.HistoryStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "datasource_history")
@Getter
@Setter
public class DatasourceHistory extends BaseEntity {

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 50)
    private HistoryEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HistoryStatus status;

    @Column(length = 1000)
    private String message;

    @Column(columnDefinition = "text") // Using text for JSON content for compatibility
    private String metadata;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt = Instant.now();

    @Column(name = "user_id") // Who triggered the event
    private String triggerUser;
}
