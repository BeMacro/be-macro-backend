package com.bemacro.ai.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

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

    @Column(name = "interaction_type")
    private String interactionType;
}
