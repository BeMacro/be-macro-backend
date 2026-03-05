package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.ReviewCommentSummaryData;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Provider for Review Comment Summary widget.
 * Shows summary of review comment activity.
 */
@Slf4j
@Component
public class ReviewCommentSummaryWidgetProvider extends AbstractGitWidgetProvider<ReviewCommentSummaryData> {

    private static final double BENCHMARK_COMMENTS_PER_PR = 3.0; // Good: 2-5 comments/PR

    public ReviewCommentSummaryWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.REVIEW_COMMENT_SUMMARY;
    }

    @Override
    public ReviewCommentSummaryData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return ReviewCommentSummaryData.builder()
                        .totalComments(0)
                        .healthStatus("UNKNOWN")
                        .benchmarkCommentsPerPr(BENCHMARK_COMMENTS_PER_PR)
                        .build();
            }

            // Collect all reviews
            List<PullRequestReview> allReviews = allPrs.stream()
                    .flatMap(pr -> pr.getReviews().stream())
                    .toList();

            int totalComments = allReviews.size();

            // Calculate average comments per PR
            double avgCommentsPerPr = allPrs.isEmpty() ? 0 :
                    (double) totalComments / allPrs.size();

            // Count PRs with comments
            long prsWithComments = allPrs.stream()
                    .filter(pr -> !pr.getReviews().isEmpty())
                    .count();
            double commentCoverage = (prsWithComments * 100.0) / allPrs.size();

            // Count substantive comments (with body text)
            long substantiveComments = allReviews.stream()
                    .filter(r -> r.getBody() != null && !r.getBody().isBlank())
                    .count();
            double substantiveRate = totalComments > 0 ?
                    (substantiveComments * 100.0) / totalComments : 0;

            // Build comment trend (for sparkline)
            List<Integer> commentTrend = buildCommentTrend(allPrs, request);

            // Determine health status
            String healthStatus = determineHealthStatus(avgCommentsPerPr, substantiveRate);

            return ReviewCommentSummaryData.builder()
                    .totalComments(totalComments)
                    .avgCommentsPerPr(roundToOneDecimal(avgCommentsPerPr))
                    .prsWithComments((int) prsWithComments)
                    .commentCoverage(roundToOneDecimal(commentCoverage))
                    .substantiveComments((int) substantiveComments)
                    .substantiveRate(roundToOneDecimal(substantiveRate))
                    .commentTrend(commentTrend)
                    .trend(TrendDirection.STABLE)
                    .healthStatus(healthStatus)
                    .benchmarkCommentsPerPr(BENCHMARK_COMMENTS_PER_PR)
                    .build();
        } catch (Exception e) {
            log.error("Error building Review Comment Summary widget for analysis {}", request.getAnalysisId(), e);
            return ReviewCommentSummaryData.builder()
                    .totalComments(0)
                    .healthStatus("UNKNOWN")
                    .benchmarkCommentsPerPr(BENCHMARK_COMMENTS_PER_PR)
                    .build();
        }
    }

    private List<Integer> buildCommentTrend(List<PullRequest> prs, WidgetRequest request) {
        if (request.getDateRange() == null || request.getDateRange().getStartDate() == null) {
            return List.of();
        }

        LocalDate startDate = request.getDateRange().getStartDate();
        LocalDate endDate = request.getDateRange().getEndDate();
        long daysBetween = ChronoUnit.DAYS.between(startDate, endDate);

        // Use weekly if period > 14 days, otherwise daily
        boolean useWeekly = daysBetween > 14;

        // Collect all reviews with their dates
        Map<LocalDate, Integer> commentsByDate = new LinkedHashMap<>();

        // Initialize all dates/weeks with 0
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            commentsByDate.put(current, 0);
            current = useWeekly ? current.plusWeeks(1) : current.plusDays(1);
        }

        // Count comments by date
        for (PullRequest pr : prs) {
            for (PullRequestReview review : pr.getReviews()) {
                if (review.getSubmittedAt() != null) {
                    LocalDate reviewDate = review.getSubmittedAt()
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate();

                    if (useWeekly) {
                        // Find the week start
                        reviewDate = startDate.plusWeeks(ChronoUnit.WEEKS.between(startDate, reviewDate));
                    }

                    if (commentsByDate.containsKey(reviewDate)) {
                        commentsByDate.merge(reviewDate, 1, Integer::sum);
                    }
                }
            }
        }

        return new ArrayList<>(commentsByDate.values());
    }

    private String determineHealthStatus(double avgCommentsPerPr, double substantiveRate) {
        // Good: 2-5 comments/PR with > 50% substantive
        if (avgCommentsPerPr >= 2 && avgCommentsPerPr <= 5 && substantiveRate >= 50) {
            return "GOOD";
        }
        // Warning: Either too few or too many comments, or low substantive rate
        if (avgCommentsPerPr >= 1 && substantiveRate >= 30) {
            return "WARNING";
        }
        // Critical: Very few comments or mostly empty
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
                col("state", "State"), col("totalComments", "Comments"),
                col("reviewRounds", "Review Rounds")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put("totalComments", pr.totalComments());
            row.put("reviewRounds", pr.countReviewRounds());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.REVIEW_COMMENT_SUMMARY.getTitle())
                .description(GitWidgetType.REVIEW_COMMENT_SUMMARY.getDescription())
                .build();
    }
}
