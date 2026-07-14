package com.bemacro.git.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "pr_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrSettingsJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "small_pr_lines")
    private Integer smallPrLines;

    @Column(name = "medium_pr_max_lines")
    private Integer mediumPrMaxLines;

    @Column(name = "large_pr_lines")
    private Integer largePrLines;

    @Column(name = "first_review_target_hours")
    private Integer firstReviewTargetHours;

    @Column(name = "merge_time_target_hours")
    private Integer mergeTimeTargetHours;

    @Column(name = "include_draft_prs")
    private Boolean includeDraftPrs;

    @Column(name = "include_closed_prs")
    private Boolean includeClosedPrs;
}
