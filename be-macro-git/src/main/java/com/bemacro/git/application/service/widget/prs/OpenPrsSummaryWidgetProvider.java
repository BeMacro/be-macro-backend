package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.OpenPrsSummaryData;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.widget.design.WidgetStyleFactory;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Provider for Open PRs Summary widget.
 * Shows current open PR count, average age, and oldest PR details.
 */
@Slf4j
@Component
public class OpenPrsSummaryWidgetProvider extends AbstractGitWidgetProvider<OpenPrsSummaryData> {

    private static final int STALE_THRESHOLD_DAYS = 7;

    public OpenPrsSummaryWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.PR_OPEN_SUMMARY;
    }

    @Override
    public OpenPrsSummaryData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);
            Instant now = Instant.now();

            // Filter to open PRs only
            List<PullRequest> openPrs = allPrs.stream()
                    .filter(pr -> pr.getState() == PullRequestState.OPEN)
                    .toList();

            int openPrCount = openPrs.size();

            // Calculate average age
            double avgAgeHours = openPrs.stream()
                    .filter(pr -> pr.getCreatedAt() != null)
                    .mapToDouble(pr -> Duration.between(pr.getCreatedAt(), now).toHours())
                    .average()
                    .orElse(0.0);

            // Find oldest PR
            PullRequest oldestPr = openPrs.stream()
                    .filter(pr -> pr.getCreatedAt() != null)
                    .min(Comparator.comparing(PullRequest::getCreatedAt))
                    .orElse(null);

            // Count stale PRs (open > STALE_THRESHOLD_DAYS)
            long stalePrCount = openPrs.stream()
                    .filter(pr -> pr.getCreatedAt() != null)
                    .filter(pr -> Duration.between(pr.getCreatedAt(), now).toDays() > STALE_THRESHOLD_DAYS)
                    .count();

            // Count draft PRs
            long draftPrCount = openPrs.stream()
                    .filter(PullRequest::isDraft)
                    .count();

            // Determine health status
            String healthStatus = determineHealthStatus(openPrCount, avgAgeHours, stalePrCount);

            // Build response
            OpenPrsSummaryData.OpenPrsSummaryDataBuilder builder = OpenPrsSummaryData.builder()
                    .openPrCount(openPrCount)
                    .avgAgeHours(Math.round(avgAgeHours * 10) / 10.0)
                    .stalePrCount((int) stalePrCount)
                    .staleThresholdDays(STALE_THRESHOLD_DAYS)
                    .draftPrCount((int) draftPrCount)
                    .healthStatus(healthStatus);

            // Add oldest PR details
            if (oldestPr != null) {
                double oldestAgeHours = Duration.between(oldestPr.getCreatedAt(), now).toHours();
                builder.oldestPrTitle(truncate(oldestPr.getTitle(), 60))
                        .oldestPrNumber(oldestPr.getNumber())
                        .oldestPrUrl(oldestPr.getWebUrl())
                        .oldestPrAgeHours(Math.round(oldestAgeHours * 10) / 10.0)
                        .oldestPrAuthor(oldestPr.getAuthor() != null ? oldestPr.getAuthor().name() : null);
            }

            // Calculate trend (compare with previous period if available)
            // For now, we don't have historical data for open PRs count
            // This would require storing snapshots
            builder.trend(TrendDirection.STABLE);

            return builder.build();
        } catch (Exception e) {
            log.error("Error building Open PRs Summary widget for analysis {}", request.getAnalysisId(), e);
            return OpenPrsSummaryData.builder()
                    .openPrCount(0)
                    .avgAgeHours(0)
                    .healthStatus("UNKNOWN")
                    .build();
        }
    }

    private String determineHealthStatus(int openPrCount, double avgAgeHours, long stalePrCount) {
        // Critical: More than 5 stale PRs or avg age > 72 hours
        if (stalePrCount > 5 || avgAgeHours > 72) {
            return "CRITICAL";
        }
        // Warning: Any stale PRs or avg age > 24 hours
        if (stalePrCount > 0 || avgAgeHours > 24) {
            return "WARNING";
        }
        // Good: No stale PRs and avg age < 24 hours
        return "GOOD";
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return null;
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength - 3) + "...";
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        Instant now = Instant.now();
        List<PullRequest> openPrs = fetchPullRequests(request).stream()
                .filter(pr -> pr.getState() == PullRequestState.OPEN)
                .collect(Collectors.toList());

        return buildPrDetailTable(openPrs, request, List.of(
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("createdAt", "Created"), col("ageDays", "Age (days)"),
                col("draft", "Draft")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put("ageDays", pr.getCreatedAt() != null
                    ? Duration.between(pr.getCreatedAt(), now).toDays() : null);
            row.put("draft", pr.isDraft());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.PR_OPEN_SUMMARY.getTitle())
                .description(GitWidgetType.PR_OPEN_SUMMARY.getDescription())
                .visualizationType("SCORECARD_GROUP")
                .styleConfig(WidgetStyleFactory.openPrsSummaryStyle())
                .build();
    }
}
