package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.ReviewWorkloadData;
import com.bemacro.git.application.service.widget.prs.dto.ReviewWorkloadData.ReviewerStats;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.integration.core.presentation.model.ReviewState;
import com.bemacro.widget.design.WidgetStyleFactory;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Provider for Reviewer Workload Distribution widget.
 * Shows distribution of review workload across team members.
 */
@Slf4j
@Component
public class ReviewWorkloadWidgetProvider extends AbstractGitWidgetProvider<ReviewWorkloadData> {

    private static final int MAX_REVIEWERS_DISPLAYED = 10;

    public ReviewWorkloadWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.REVIEW_WORKLOAD_DISTRIBUTION;
    }

    @Override
    public ReviewWorkloadData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            // Collect all reviews
            List<ReviewWithContext> allReviews = allPrs.stream()
                    .flatMap(pr -> pr.getReviews().stream()
                            .map(review -> new ReviewWithContext(pr, review)))
                    .toList();

            if (allReviews.isEmpty()) {
                return ReviewWorkloadData.builder()
                        .reviewers(List.of())
                        .totalReviewers(0)
                        .totalReviews(0)
                        .giniCoefficient(0.0)
                        .isWorkloadBalanced(true)
                        .build();
            }

            // Group reviews by reviewer email
            Map<String, List<ReviewWithContext>> reviewsByReviewer = allReviews.stream()
                    .collect(Collectors.groupingBy(r -> r.review.getReviewer().email()));

            int totalReviews = allReviews.size();

            // Build reviewer stats
            List<ReviewerStats> reviewerStatsList = reviewsByReviewer.entrySet().stream()
                    .map(entry -> buildReviewerStats(entry.getKey(), entry.getValue(), totalReviews))
                    .sorted(Comparator.comparingInt(ReviewerStats::getReviewCount).reversed())
                    .limit(MAX_REVIEWERS_DISPLAYED)
                    .toList();

            // Calculate Gini coefficient
            List<Integer> reviewCounts = reviewsByReviewer.values().stream()
                    .map(List::size)
                    .sorted()
                    .toList();
            double gini = calculateGiniCoefficient(reviewCounts);

            // Calculate top reviewer percentages
            double topReviewerPct = reviewerStatsList.isEmpty() ? 0 :
                    reviewerStatsList.get(0).getReviewPercentage();

            double top3Pct = reviewerStatsList.stream()
                    .limit(3)
                    .mapToDouble(ReviewerStats::getReviewPercentage)
                    .sum();

            // Calculate averages
            double avgReviewsPerReviewer = (double) totalReviews / reviewsByReviewer.size();

            return ReviewWorkloadData.builder()
                    .reviewers(reviewerStatsList)
                    .totalReviewers(reviewsByReviewer.size())
                    .totalReviews(totalReviews)
                    .avgReviewsPerReviewer(roundToOneDecimal(avgReviewsPerReviewer))
                    .giniCoefficient(roundToTwoDecimals(gini))
                    .isWorkloadBalanced(gini < 0.5)
                    .topReviewerPercentage(roundToOneDecimal(topReviewerPct))
                    .top3ReviewersPercentage(roundToOneDecimal(top3Pct))
                    .build();
        } catch (Exception e) {
            log.error("Error building Reviewer Workload widget for analysis {}", request.getAnalysisId(), e);
            return ReviewWorkloadData.builder()
                    .reviewers(List.of())
                    .totalReviewers(0)
                    .totalReviews(0)
                    .giniCoefficient(0.0)
                    .isWorkloadBalanced(true)
                    .build();
        }
    }

    private ReviewerStats buildReviewerStats(String email, List<ReviewWithContext> reviews, int totalReviews) {
        String name = reviews.get(0).review.getReviewer().name();

        int reviewCount = reviews.size();
        double reviewPercentage = (reviewCount * 100.0) / totalReviews;

        int approvedCount = (int) reviews.stream()
                .filter(r -> r.review.getState() == ReviewState.APPROVED)
                .count();

        int changesRequestedCount = (int) reviews.stream()
                .filter(r -> r.review.getState() == ReviewState.CHANGES_REQUESTED)
                .count();

        double approvalRate = reviewCount > 0 ? (approvedCount * 100.0) / reviewCount : 0;

        // Calculate average response time (PR created to review submitted)
        Double avgResponseHours = calculateAvgResponseHours(reviews);

        return ReviewerStats.builder()
                .name(name != null ? name : email)
                .email(email)
                .reviewCount(reviewCount)
                .reviewPercentage(roundToOneDecimal(reviewPercentage))
                .approvedCount(approvedCount)
                .changesRequestedCount(changesRequestedCount)
                .approvalRate(roundToOneDecimal(approvalRate))
                .avgResponseHours(avgResponseHours != null ? roundToOneDecimal(avgResponseHours) : null)
                .build();
    }

    private Double calculateAvgResponseHours(List<ReviewWithContext> reviews) {
        List<Long> responseTimes = reviews.stream()
                .filter(r -> r.pr.getCreatedAt() != null && r.review.getSubmittedAt() != null)
                .map(r -> Duration.between(r.pr.getCreatedAt(), r.review.getSubmittedAt()).toHours())
                .filter(hours -> hours >= 0) // Filter out negative values (data issues)
                .toList();

        if (responseTimes.isEmpty()) return null;

        return responseTimes.stream()
                .mapToLong(Long::longValue)
                .average()
                .orElse(0.0);
    }

    /**
     * Calculate Gini coefficient to measure inequality in workload distribution.
     * 0 = perfect equality (everyone has same workload)
     * 1 = perfect inequality (one person does all work)
     */
    private double calculateGiniCoefficient(List<Integer> sortedValues) {
        if (sortedValues.isEmpty() || sortedValues.size() == 1) return 0.0;

        int n = sortedValues.size();
        double sum = sortedValues.stream().mapToInt(Integer::intValue).sum();
        if (sum == 0) return 0.0;

        double cumulativeSum = 0;
        double weightedSum = 0;
        for (int i = 0; i < n; i++) {
            cumulativeSum += sortedValues.get(i);
            weightedSum += (i + 1) * sortedValues.get(i);
        }

        return (2.0 * weightedSum) / (n * sum) - (n + 1.0) / n;
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100) / 100.0;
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
                col("state", "State"), col("reviewerCount", "Reviewers"),
                col("createdAt", "Created")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put("reviewerCount", pr.reviewerCount());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.REVIEW_WORKLOAD_DISTRIBUTION.getTitle())
                .description(GitWidgetType.REVIEW_WORKLOAD_DISTRIBUTION.getDescription())
                .visualizationType("BAR_CHART_HORIZONTAL")
                .styleConfig(WidgetStyleFactory.reviewerWorkloadStyle())
                .build();
    }

    /**
     * Helper class to keep PR context with review.
     */
    private record ReviewWithContext(PullRequest pr, PullRequestReview review) {}
}
