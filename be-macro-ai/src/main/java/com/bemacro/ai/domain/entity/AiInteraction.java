package com.bemacro.ai.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "ai_interactions")
@Getter
@Setter
public class AiInteraction extends BaseEntity {

    @ManyToOne
    @JoinColumn(name = "account_id", nullable = false)
    private AiAccount account;

    @Column(nullable = false)
    private Instant timestamp;

    @Column(length = 100)
    private String model;

    @Column(length = 50)
    private String provider;

    @Column(name = "prompt_tokens")
    private int promptTokens;

    @Column(name = "completion_tokens")
    private int completionTokens;

    @Column(name = "total_tokens")
    private int totalTokens;

    @Column(name = "duration_ms")
    private long durationMs;

    @Column(name = "external_id", unique = true)
    private String externalId;

    @Column(name = "conversation_id")
    private String conversationId;

    @Column(name = "interaction_type")
    private String interactionType;

    @Column(name = "raw_data", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> rawData;

    @Column(name = "metadata", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> metadata;
}
