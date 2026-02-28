package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.ReviewFirstPassData;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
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

/**
 * Provider for First Pass Approval Distribution widget.
 * Shows distribution of PRs approved on first pass vs requiring changes.
 */
@Slf4j
@Component
public class ReviewFirstPassWidgetProvider extends AbstractGitWidgetProvider<ReviewFirstPassData> {

    private static final double BENCHMARK_FIRST_PASS_RATE = 80.0; // Elite: > 80%

    public ReviewFirstPassWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.REVIEW_FIRST_PASS_DISTRIBUTION;
    }

    @Override
    public ReviewFirstPassData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return ReviewFirstPassData.builder()
                        .totalPrsReviewed(0)
                        .healthStatus("UNKNOWN")
                        .benchmarkFirstPassRate(BENCHMARK_FIRST_PASS_RATE)
                        .build();
            }

            // Separate PRs with and without reviews
            List<PullRequest> prsWithReviews = allPrs.stream()
                    .filter(pr -> !pr.getReviews().isEmpty())
                    .toList();

            int noReviewCount = allPrs.size() - prsWithReviews.size();

            if (prsWithReviews.isEmpty()) {
                return ReviewFirstPassData.builder()
                        .totalPrsReviewed(0)
                        .noReviewCount(noReviewCount)
                        .healthStatus("UNKNOWN")
                        .benchmarkFirstPassRate(BENCHMARK_FIRST_PASS_RATE)
                        .build();
            }

            // Count first pass approved vs changes requested
            int firstPassApproved = (int) prsWithReviews.stream()
                    .filter(PullRequest::isFirstPassApproval)
                    .count();

            int changesRequested = prsWithReviews.size() - firstPassApproved;

            // Calculate percentages
            int totalReviewed = prsWithReviews.size();
            double firstPassPercentage = (firstPassApproved * 100.0) / totalReviewed;
            double changesRequestedPercentage = (changesRequested * 100.0) / totalReviewed;

            // Determine health status
            String healthStatus = determineHealthStatus(firstPassPercentage);

            return ReviewFirstPassData.builder()
                    .totalPrsReviewed(totalReviewed)
                    .firstPassApprovedCount(firstPassApproved)
                    .firstPassApprovedPercentage(roundToOneDecimal(firstPassPercentage))
                    .changesRequestedCount(changesRequested)
                    .changesRequestedPercentage(roundToOneDecimal(changesRequestedPercentage))
                    .noReviewCount(noReviewCount)
                    .trend(TrendDirection.STABLE)
                    .healthStatus(healthStatus)
                    .benchmarkFirstPassRate(BENCHMARK_FIRST_PASS_RATE)
                    .build();
        } catch (Exception e) {
            log.error("Error building First Pass Approval widget for analysis {}", request.getAnalysisId(), e);
            return ReviewFirstPassData.builder()
                    .totalPrsReviewed(0)
                    .healthStatus("UNKNOWN")
                    .benchmarkFirstPassRate(BENCHMARK_FIRST_PASS_RATE)
                    .build();
        }
    }

    private String determineHealthStatus(double firstPassRate) {
        // Good: > 80%
        if (firstPassRate >= BENCHMARK_FIRST_PASS_RATE) {
            return "GOOD";
        }
        // Warning: 60-80%
        if (firstPassRate >= 60) {
            return "WARNING";
        }
        // Critical: < 60%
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
        List<PullRequest> prs = fetchPullRequests(request).stream()
                .filter(pr -> !pr.getReviews().isEmpty())
                .toList();

        return buildPrDetailTable(new ArrayList<>(prs), request, List.of(
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("firstPassApproval", "First Pass"), col("reviewRounds", "Review Rounds"),
                col("state", "State")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put("firstPassApproval", pr.isFirstPassApproval());
            row.put("reviewRounds", pr.countReviewRounds());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.REVIEW_FIRST_PASS_DISTRIBUTION.getTitle())
                .description(GitWidgetType.REVIEW_FIRST_PASS_DISTRIBUTION.getDescription())
                .visualizationType("DONUT_CHART")
                .styleConfig(WidgetStyleFactory.firstPassDistributionStyle())
                .build();
    }
}
