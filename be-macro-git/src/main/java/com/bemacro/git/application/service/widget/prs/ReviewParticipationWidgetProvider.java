package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.ReviewParticipationData;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.integration.core.presentation.model.ReviewState;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Provider for Review Participation Summary widget.
 * Shows review participation metrics: reviewers per PR, first pass approval rate.
 */
@Slf4j
@Component
public class ReviewParticipationWidgetProvider extends AbstractGitWidgetProvider<ReviewParticipationData> {

    private static final double BENCHMARK_REVIEWERS_PER_PR = 2.0;  // Elite: > 2 reviewers/PR
    private static final double BENCHMARK_FIRST_PASS_RATE = 80.0; // Elite: > 80% first pass approval

    public ReviewParticipationWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.REVIEW_PARTICIPATION_SUMMARY;
    }

    @Override
    public ReviewParticipationData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return ReviewParticipationData.builder()
                        .totalPrs(0)
                        .healthStatus("UNKNOWN")
                        .benchmarkReviewersPerPr(BENCHMARK_REVIEWERS_PER_PR)
                        .benchmarkFirstPassRate(BENCHMARK_FIRST_PASS_RATE)
                        .build();
            }

            // Count PRs with at least one review
            long prsWithReviews = allPrs.stream()
                    .filter(pr -> !pr.getReviews().isEmpty())
                    .count();

            // Calculate total reviews and unique reviewers
            int totalReviews = allPrs.stream()
                    .mapToInt(pr -> pr.getReviews().size())
                    .sum();

            Set<String> uniqueReviewers = allPrs.stream()
                    .flatMap(pr -> pr.getReviews().stream())
                    .map(review -> review.getReviewer().email())
                    .collect(Collectors.toSet());

            // Calculate average reviewers per PR
            double avgReviewersPerPr = allPrs.stream()
                    .mapToInt(PullRequest::reviewerCount)
                    .average()
                    .orElse(0.0);

            // Calculate first pass approval rate
            long firstPassApproved = allPrs.stream()
                    .filter(PullRequest::isFirstPassApproval)
                    .filter(pr -> !pr.getReviews().isEmpty()) // Only count PRs with reviews
                    .count();

            double firstPassApprovalRate = prsWithReviews > 0
                    ? (firstPassApproved * 100.0) / prsWithReviews
                    : 0.0;

            // Calculate review coverage
            double reviewCoverage = (prsWithReviews * 100.0) / allPrs.size();

            // Calculate average review rounds
            double avgReviewRounds = allPrs.stream()
                    .filter(pr -> !pr.getReviews().isEmpty())
                    .mapToInt(PullRequest::countReviewRounds)
                    .average()
                    .orElse(0.0);

            // Count reviews by state
            int approvedCount = (int) allPrs.stream()
                    .flatMap(pr -> pr.getReviews().stream())
                    .filter(r -> r.getState() == ReviewState.APPROVED)
                    .count();

            int changesRequestedCount = (int) allPrs.stream()
                    .flatMap(pr -> pr.getReviews().stream())
                    .filter(r -> r.getState() == ReviewState.CHANGES_REQUESTED)
                    .count();

            int commentedCount = (int) allPrs.stream()
                    .flatMap(pr -> pr.getReviews().stream())
                    .filter(r -> r.getState() == ReviewState.COMMENTED)
                    .count();

            // Determine health status
            String healthStatus = determineHealthStatus(avgReviewersPerPr, firstPassApprovalRate);

            return ReviewParticipationData.builder()
                    .totalPrs(allPrs.size())
                    .totalReviews(totalReviews)
                    .totalReviewers(uniqueReviewers.size())
                    .avgReviewersPerPr(roundToOneDecimal(avgReviewersPerPr))
                    .firstPassApprovalRate(roundToOneDecimal(firstPassApprovalRate))
                    .reviewCoverage(roundToOneDecimal(reviewCoverage))
                    .avgReviewRounds(roundToOneDecimal(avgReviewRounds))
                    .approvedCount(approvedCount)
                    .changesRequestedCount(changesRequestedCount)
                    .commentedCount(commentedCount)
                    .trend(TrendDirection.STABLE)
                    .healthStatus(healthStatus)
                    .benchmarkReviewersPerPr(BENCHMARK_REVIEWERS_PER_PR)
                    .benchmarkFirstPassRate(BENCHMARK_FIRST_PASS_RATE)
                    .build();
        } catch (Exception e) {
            log.error("Error building Review Participation widget for analysis {}", request.getAnalysisId(), e);
            return ReviewParticipationData.builder()
                    .totalPrs(0)
                    .healthStatus("UNKNOWN")
                    .benchmarkReviewersPerPr(BENCHMARK_REVIEWERS_PER_PR)
                    .benchmarkFirstPassRate(BENCHMARK_FIRST_PASS_RATE)
                    .build();
        }
    }

    private String determineHealthStatus(double avgReviewersPerPr, double firstPassApprovalRate) {
        // Elite: > 2 reviewers/PR AND > 80% first pass
        if (avgReviewersPerPr >= BENCHMARK_REVIEWERS_PER_PR && firstPassApprovalRate >= BENCHMARK_FIRST_PASS_RATE) {
            return "GOOD";
        }
        // Good: >= 1.5 reviewers/PR AND >= 60% first pass
        if (avgReviewersPerPr >= 1.5 && firstPassApprovalRate >= 60) {
            return "WARNING";
        }
        // Needs work
        return "CRITICAL";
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
                col("reviewerCount", "Reviewers"), col("firstPassApproval", "First Pass"),
                col("state", "State")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put("reviewerCount", pr.reviewerCount());
            row.put("firstPassApproval", pr.isFirstPassApproval());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.REVIEW_PARTICIPATION_SUMMARY.getTitle())
                .description(GitWidgetType.REVIEW_PARTICIPATION_SUMMARY.getDescription())
                .build();
    }
}
