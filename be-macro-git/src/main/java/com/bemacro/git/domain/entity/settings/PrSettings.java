package com.bemacro.git.domain.entity.settings;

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
public class PrSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // PR Size Thresholds
    @Column(name = "small_pr_lines")
    private Integer smallPrLines;

    @Column(name = "medium_pr_max_lines")
    private Integer mediumPrMaxLines;

    @Column(name = "large_pr_lines")
    private Integer largePrLines;

    // PR Time Targets
    @Column(name = "first_review_target_hours")
    private Integer firstReviewTargetHours;

    @Column(name = "merge_time_target_hours")
    private Integer mergeTimeTargetHours;

    // PR Filters
    @Column(name = "include_draft_prs")
    private Boolean includeDraftPrs;

    @Column(name = "include_closed_prs")
    private Boolean includeClosedPrs;
}
