package com.bemacro.git.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * JPA entity for FileChurnMetrics.
 * Tracks file-level churn metrics for bottleneck detection.
 *
 * @author Ömer Karabaş
 */
@Entity
@Table(name = "file_churn_metrics", indexes = {
        @Index(name = "idx_file_churn_analysis", columnList = "analysis_id"),
        @Index(name = "idx_file_churn_file", columnList = "file_path"),
        @Index(name = "idx_file_churn_period", columnList = "period_end")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileChurnMetricsJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "period_start", nullable = false)
    private Instant periodStart;

    @Column(name = "period_end", nullable = false)
    private Instant periodEnd;

    @Column(name = "change_count", nullable = false)
    private int changeCount;

    @Column(name = "unique_authors", columnDefinition = "jsonb", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private List<String> uniqueAuthors;

    @Column(name = "lines_changed")
    private Integer linesChanged;

    @Column(name = "risk_level", nullable = false, length = 20)
    private String riskLevel;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
