package com.bemacro.git.application.service.metrics;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.valueobject.metrics.ComputedPrMetrics;
import com.bemacro.git.domain.valueobject.metrics.CycleTimeBreakdown;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.integration.core.model.ReviewState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Calculator for Pull Request metrics.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PrMetricCalculator {

    /**
     * Calculates complete computed metrics for a PR.
     *
     * @param pr The pull request
     * @param linkedCommits Commits that belong to this PR (for aggregation)
     */
    public ComputedPrMetrics calculateForPr(PullRequest pr, List<Commit> linkedCommits) {
        CycleTimeBreakdown cycleTime = calculateCycleTimeBreakdown(pr, linkedCommits);
        
        // Aggregate from commits
        int totalAdditions = 0;
        int totalDeletions = 0;
        int filesChanged = 0;
        WorkTypeBreakdown aggregatedWorkType = WorkTypeBreakdown.empty();
        double totalContributionScore = 0.0;
        
        for (Commit commit : linkedCommits) {
            totalAdditions += commit.totalNewLines();
            totalDeletions += commit.totalDeletedLines();
            filesChanged += commit.fileCount();
            
            if (commit.hasComputedMetrics()) {
                aggregatedWorkType = aggregatedWorkType.add(commit.getComputedMetrics().workTypeBreakdown());
                totalContributionScore += commit.getComputedMetrics().contributionScore();
            }
        }
        
        PrSizeCategory sizeCategory = PrSizeCategory.fromAdditionsAndDeletions(totalAdditions, totalDeletions);
        int reviewRounds = pr.countReviewRounds();
        int totalComments = pr.totalComments();
        boolean firstPassApproval = pr.isFirstPassApproval();
        
        return ComputedPrMetrics.builder()
                .cycleTimeBreakdown(cycleTime)
                .sizeCategory(sizeCategory)
                .reviewRounds(reviewRounds)
                .totalComments(totalComments)
                .totalAdditions(totalAdditions)
                .totalDeletions(totalDeletions)
                .filesChanged(filesChanged)
                .commitCount(linkedCommits.size())
                .firstPassApproval(firstPassApproval)
                .aggregatedWorkType(aggregatedWorkType)
                .contributionScore(totalContributionScore)
                .calculatedAt(Instant.now())
                .build();
    }

    /**
     * Calculates cycle time breakdown for a PR.
     *
     * Phases:
     * - CODING: First commit → PR created
     * - PICKUP: PR created → First review
     * - REVIEW: First review → Last approval (or merge if no approval)
     * - MERGE: Last approval → Merged
     */
    public CycleTimeBreakdown calculateCycleTimeBreakdown(PullRequest pr, List<Commit> linkedCommits) {
        Long codingMinutes = null;
        Long pickupMinutes = null;
        Long reviewMinutes = null;
        Long mergeMinutes = null;
        
        Instant prCreated = pr.getCreatedAt();
        Instant prMerged = pr.getMergedAt();
        
        // Find first commit date
        Optional<Instant> firstCommitDate = linkedCommits.stream()
                .map(Commit::getAuthorDate)
                .filter(d -> d != null)
                .min(Comparator.naturalOrder());
        
        // Find first review
        Optional<Instant> firstReviewDate = pr.getReviews().stream()
                .map(PullRequestReview::getSubmittedAt)
                .filter(d -> d != null)
                .min(Comparator.naturalOrder());
        
        // Find last approval
        Optional<Instant> lastApprovalDate = pr.getReviews().stream()
                .filter(r -> r.getState() == ReviewState.APPROVED)
                .map(PullRequestReview::getSubmittedAt)
                .filter(d -> d != null)
                .max(Comparator.naturalOrder());
        
        // Calculate coding time
        if (firstCommitDate.isPresent() && prCreated != null) {
            Duration coding = Duration.between(firstCommitDate.get(), prCreated);
            if (!coding.isNegative()) {
                codingMinutes = coding.toMinutes();
            }
        }
        
        // Calculate pickup time
        if (prCreated != null && firstReviewDate.isPresent()) {
            Duration pickup = Duration.between(prCreated, firstReviewDate.get());
            if (!pickup.isNegative()) {
                pickupMinutes = pickup.toMinutes();
            }
        }
        
        // Calculate review time
        if (firstReviewDate.isPresent()) {
            Instant reviewEnd = lastApprovalDate.orElse(prMerged);
            if (reviewEnd != null) {
                Duration review = Duration.between(firstReviewDate.get(), reviewEnd);
                if (!review.isNegative()) {
                    reviewMinutes = review.toMinutes();
                }
            }
        }
        
        // Calculate merge time
        if (lastApprovalDate.isPresent() && prMerged != null) {
            Duration merge = Duration.between(lastApprovalDate.get(), prMerged);
            if (!merge.isNegative()) {
                mergeMinutes = merge.toMinutes();
            }
        }
        
        return CycleTimeBreakdown.builder()
                .codingMinutes(codingMinutes)
                .pickupMinutes(pickupMinutes)
                .reviewMinutes(reviewMinutes)
                .mergeMinutes(mergeMinutes)
                .build();
    }
}
