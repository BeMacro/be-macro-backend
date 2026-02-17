package com.bemacro.specification.infrastructure.adapter.persistence.specification;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Persisted result of bottleneck detection for a specification analysis.
 * Stored in specification module's DB; enables historical data and trend analysis.
 *
 * @author Ömer Karabas
 */
@Entity
@Table(name = "specification_bottleneck_detection_results", indexes = {
        @Index(name = "idx_spec_bottleneck_analysis", columnList = "analysis_id"),
        @Index(name = "idx_spec_bottleneck_analysis_range", columnList = "analysis_id, date_range_start, date_range_end")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationBottleneckDetectionResultJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

    @Column(name = "rule_code", nullable = false, length = 50)
    private String ruleCode;

    @Column(name = "severity", nullable = false, length = 20)
    private String severity;

    @Column(name = "root_cause_message", columnDefinition = "text")
    private String rootCauseMessage;

    @Column(name = "subject_type", nullable = false, length = 20)
    private String subjectType;

    @Column(name = "subject_id", length = 255)
    private String subjectId;

    @Column(name = "affected_count", nullable = false)
    private int affectedCount;

    @Column(name = "payload", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> payload;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt;

    @Column(name = "date_range_start", nullable = false)
    private Instant dateRangeStart;

    @Column(name = "date_range_end", nullable = false)
    private Instant dateRangeEnd;
}
