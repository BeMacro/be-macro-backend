package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.ReviewQualityScoreData;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.metrics.CycleTimeBreakdown;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.widget.design.WidgetStyleFactory;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider for Review Quality Score widget.
 * Composite score measuring overall review quality based on:
 * - Participation (reviewers per PR)
 * - Turnaround (pickup + review time)
 * - First Pass Approval rate
 * - Comment Depth (substantive comments)
 */
@Slf4j
@Component
public class ReviewQualityScoreWidgetProvider extends AbstractGitWidgetProvider<ReviewQualityScoreData> {

    // Weights for composite score
    private static final double PARTICIPATION_WEIGHT = 0.25;
    private static final double TURNAROUND_WEIGHT = 0.25;
    private static final double FIRST_PASS_WEIGHT = 0.25;
    private static final double COMMENT_DEPTH_WEIGHT = 0.25;

    // Benchmark values for scoring
    private static final double ELITE_REVIEWERS_PER_PR = 2.0;
    private static final double ELITE_PICKUP_HOURS = 8.0;
    private static final double ELITE_REVIEW_HOURS = 24.0;
    private static final double ELITE_FIRST_PASS_RATE = 80.0;
    private static final double IDEAL_COMMENTS_PER_PR = 3.0;

    public ReviewQualityScoreWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.REVIEW_QUALITY_SCORE;
    }

    @Override
    public ReviewQualityScoreData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return ReviewQualityScoreData.builder()
                        .overallScore(0)
                        .healthStatus("UNKNOWN")
                        .totalPrs(0)
                        .participationWeight(PARTICIPATION_WEIGHT)
                        .turnaroundWeight(TURNAROUND_WEIGHT)
                        .firstPassWeight(FIRST_PASS_WEIGHT)
                        .commentDepthWeight(COMMENT_DEPTH_WEIGHT)
                        .build();
            }

            // Calculate component metrics
            double avgReviewersPerPr = calculateAvgReviewersPerPr(allPrs);
            double avgPickupHours = calculateAvgPickupHours(allPrs);
            double avgReviewHours = calculateAvgReviewHours(allPrs);
            double firstPassRate = calculateFirstPassRate(allPrs);
            double avgCommentsPerPr = calculateAvgCommentsPerPr(allPrs);

            // Calculate component scores (0-100)
            int participationScore = calculateParticipationScore(avgReviewersPerPr);
            int turnaroundScore = calculateTurnaroundScore(avgPickupHours, avgReviewHours);
            int firstPassScore = calculateFirstPassScore(firstPassRate);
            int commentDepthScore = calculateCommentDepthScore(avgCommentsPerPr, allPrs);

            // Calculate weighted overall score
            int overallScore = (int) Math.round(
                    participationScore * PARTICIPATION_WEIGHT +
                    turnaroundScore * TURNAROUND_WEIGHT +
                    firstPassScore * FIRST_PASS_WEIGHT +
                    commentDepthScore * COMMENT_DEPTH_WEIGHT
            );

            // Determine health status
            String healthStatus = determineHealthStatus(overallScore);

            return ReviewQualityScoreData.builder()
                    .overallScore(overallScore)
                    .participationScore(participationScore)
                    .turnaroundScore(turnaroundScore)
                    .firstPassScore(firstPassScore)
                    .commentDepthScore(commentDepthScore)
                    .participationWeight(PARTICIPATION_WEIGHT)
                    .turnaroundWeight(TURNAROUND_WEIGHT)
                    .firstPassWeight(FIRST_PASS_WEIGHT)
                    .commentDepthWeight(COMMENT_DEPTH_WEIGHT)
                    .trend(TrendDirection.STABLE)
                    .healthStatus(healthStatus)
                    .avgReviewersPerPr(roundToOneDecimal(avgReviewersPerPr))
                    .avgPickupHours(roundToOneDecimal(avgPickupHours))
                    .avgReviewHours(roundToOneDecimal(avgReviewHours))
                    .firstPassApprovalRate(roundToOneDecimal(firstPassRate))
                    .avgCommentsPerPr(roundToOneDecimal(avgCommentsPerPr))
                    .totalPrs(allPrs.size())
                    .build();
        } catch (Exception e) {
            log.error("Error building Review Quality Score widget for analysis {}", request.getAnalysisId(), e);
            return ReviewQualityScoreData.builder()
                    .overallScore(0)
                    .healthStatus("UNKNOWN")
                    .totalPrs(0)
                    .build();
        }
    }

    // ========== Metric Calculations ==========

    private double calculateAvgReviewersPerPr(List<PullRequest> prs) {
        return prs.stream()
                .mapToInt(PullRequest::reviewerCount)
                .average()
                .orElse(0.0);
    }

    private double calculateAvgPickupHours(List<PullRequest> prs) {
        return prs.stream()
                .filter(pr -> pr.getState() == PullRequestState.MERGED)
                .filter(PullRequest::hasComputedMetrics)
                .map(pr -> pr.getComputedMetrics().cycleTimeBreakdown())
                .filter(Objects::nonNull)
                .map(CycleTimeBreakdown::pickupHours)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    private double calculateAvgReviewHours(List<PullRequest> prs) {
        return prs.stream()
                .filter(pr -> pr.getState() == PullRequestState.MERGED)
                .filter(PullRequest::hasComputedMetrics)
                .map(pr -> pr.getComputedMetrics().cycleTimeBreakdown())
                .filter(Objects::nonNull)
                .map(CycleTimeBreakdown::reviewHours)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    private double calculateFirstPassRate(List<PullRequest> prs) {
        List<PullRequest> prsWithReviews = prs.stream()
                .filter(pr -> !pr.getReviews().isEmpty())
                .toList();

        if (prsWithReviews.isEmpty()) return 0.0;

        long firstPassApproved = prsWithReviews.stream()
                .filter(PullRequest::isFirstPassApproval)
                .count();

        return (firstPassApproved * 100.0) / prsWithReviews.size();
    }

    private double calculateAvgCommentsPerPr(List<PullRequest> prs) {
        if (prs.isEmpty()) return 0.0;

        int totalComments = prs.stream()
                .mapToInt(pr -> pr.getReviews().size())
                .sum();

        return (double) totalComments / prs.size();
    }

    // ========== Score Calculations (0-100) ==========

    /**
     * Participation score: Higher = more reviewers per PR
     * 100 = >= 2 reviewers/PR (Elite)
     * 50 = 1 reviewer/PR
     * 0 = 0 reviewers/PR
     */
    private int calculateParticipationScore(double avgReviewersPerPr) {
        if (avgReviewersPerPr >= ELITE_REVIEWERS_PER_PR) return 100;
        if (avgReviewersPerPr <= 0) return 0;
        return (int) Math.round((avgReviewersPerPr / ELITE_REVIEWERS_PER_PR) * 100);
    }

    /**
     * Turnaround score: Lower time = higher score
     * 100 = pickup < 8h AND review < 24h
     * Score decreases as times increase
     */
    private int calculateTurnaroundScore(double avgPickupHours, double avgReviewHours) {
        // Score each component
        int pickupScore = avgPickupHours <= ELITE_PICKUP_HOURS ? 100 :
                Math.max(0, 100 - (int) ((avgPickupHours - ELITE_PICKUP_HOURS) / ELITE_PICKUP_HOURS * 50));

        int reviewScore = avgReviewHours <= ELITE_REVIEW_HOURS ? 100 :
                Math.max(0, 100 - (int) ((avgReviewHours - ELITE_REVIEW_HOURS) / ELITE_REVIEW_HOURS * 50));

        return (pickupScore + reviewScore) / 2;
    }

    /**
     * First pass score: Directly maps first pass rate to score
     * 100 = 100% first pass approval
     * 80 = 80% first pass approval (Elite benchmark)
     */
    private int calculateFirstPassScore(double firstPassRate) {
        return (int) Math.round(firstPassRate);
    }

    /**
     * Comment depth score: Based on avg comments per PR and substantive ratio
     * Ideal is 2-5 comments per PR with substantive content
     */
    private int calculateCommentDepthScore(double avgCommentsPerPr, List<PullRequest> prs) {
        // Calculate substantive comment rate
        long totalComments = prs.stream()
                .flatMap(pr -> pr.getReviews().stream())
                .count();

        long substantiveComments = prs.stream()
                .flatMap(pr -> pr.getReviews().stream())
                .filter(r -> r.getBody() != null && !r.getBody().isBlank())
                .count();

        double substantiveRate = totalComments > 0 ? (substantiveComments * 100.0) / totalComments : 0;

        // Score based on both quantity and quality
        int quantityScore;
        if (avgCommentsPerPr >= 2 && avgCommentsPerPr <= 5) {
            quantityScore = 100; // Ideal range
        } else if (avgCommentsPerPr < 2) {
            quantityScore = (int) (avgCommentsPerPr / 2 * 100);
        } else {
            // Too many comments might indicate issues
            quantityScore = Math.max(50, 100 - (int) ((avgCommentsPerPr - 5) * 10));
        }

        int qualityScore = (int) substantiveRate;

        return (quantityScore + qualityScore) / 2;
    }

    // ========== Helper Methods ==========

    private String determineHealthStatus(int overallScore) {
        if (overallScore >= 85) return "EXCELLENT";
        if (overallScore >= 70) return "GOOD";
        return "NEEDS_WORK";
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);

        return buildPrDetailTable(new ArrayList<>(prs), request, List.of(
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("firstPassApproval", "First Pass"), col("reviewRounds", "Review Rounds"),
                col("totalComments", "Comments")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put("firstPassApproval", pr.isFirstPassApproval());
            row.put("reviewRounds", pr.countReviewRounds());
            row.put("totalComments", pr.totalComments());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.REVIEW_QUALITY_SCORE.getTitle())
                .description(GitWidgetType.REVIEW_QUALITY_SCORE.getDescription())
                .visualizationType("GAUGE")
                .styleConfig(WidgetStyleFactory.reviewQualityScoreStyle())
                .build();
    }
}
