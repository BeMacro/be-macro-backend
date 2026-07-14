package com.bemacro.git.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "excluded_commits",
       uniqueConstraints = @UniqueConstraint(columnNames = {"analysis_id", "commit_sha"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExcludedCommitJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

    @Column(name = "commit_sha", nullable = false, length = 40)
    private String commitSha;

    @Column(name = "excluded_at", nullable = false)
    @Builder.Default
    private Instant excludedAt = Instant.now();

    @Column(name = "excluded_by")
    private String excludedBy;

    @Column(name = "reason")
    private String reason;
}
