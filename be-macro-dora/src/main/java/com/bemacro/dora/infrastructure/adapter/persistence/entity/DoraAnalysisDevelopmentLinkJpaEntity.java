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
@Table(name = "dora_analysis_development_links",
       uniqueConstraints = @UniqueConstraint(columnNames = {"dora_analysis_id", "development_analysis_id"}))
public class DoraAnalysisDevelopmentLinkJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "dora_analysis_id", nullable = false)
    private UUID doraAnalysisId;

    @Column(name = "development_analysis_id", nullable = false)
    private UUID developmentAnalysisId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
