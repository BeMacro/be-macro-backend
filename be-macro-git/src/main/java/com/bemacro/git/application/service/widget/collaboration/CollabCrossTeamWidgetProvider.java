package com.bemacro.git.application.service.widget.collaboration;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.collaboration.dto.CollabCrossTeamData;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.design.WidgetStyleFactory;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Provider for Cross-Team Reviews widget.
 * Shows rate of PRs reviewed by members outside the author's team.
 * Team is extracted from email domain.
 */
@Slf4j
@Component
public class CollabCrossTeamWidgetProvider extends AbstractGitWidgetProvider<CollabCrossTeamData> {

    private static final double BENCHMARK_CROSS_TEAM_RATE = 20.0; // Elite: > 20%

    public CollabCrossTeamWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.COLLAB_CROSS_TEAM_RATE;
    }

    @Override
    public CollabCrossTeamData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return CollabCrossTeamData.builder()
                        .totalPrsWithReview(0)
                        .healthStatus("UNKNOWN")
                        .benchmarkCrossTeamRate(BENCHMARK_CROSS_TEAM_RATE)
                        .build();
            }

            int crossTeamCount = 0;
            int sameTeamOnlyCount = 0;
            int noReviewCount = 0;
            Set<String> allTeams = new HashSet<>();

            for (PullRequest pr : allPrs) {
                if (pr.getReviews().isEmpty()) {
                    noReviewCount++;
                    continue;
                }

                if (pr.getAuthor() == null) {
                    sameTeamOnlyCount++; // Can't determine, assume same team
                    continue;
                }

                String authorTeam = extractTeam(pr.getAuthor().email());
                allTeams.add(authorTeam);

                boolean hasCrossTeamReviewer = false;
                for (PullRequestReview review : pr.getReviews()) {
                    if (review.getReviewer() == null) continue;

                    String reviewerTeam = extractTeam(review.getReviewer().email());
                    allTeams.add(reviewerTeam);

                    if (!authorTeam.equalsIgnoreCase(reviewerTeam)) {
                        hasCrossTeamReviewer = true;
                        break; // At least one cross-team reviewer found
                    }
                }

                if (hasCrossTeamReviewer) {
                    crossTeamCount++;
                } else {
                    sameTeamOnlyCount++;
                }
            }

            int totalWithReview = crossTeamCount + sameTeamOnlyCount;
            double crossTeamRate = totalWithReview > 0
                    ? (crossTeamCount * 100.0) / totalWithReview
                    : 0.0;
            double sameTeamRate = totalWithReview > 0
                    ? (sameTeamOnlyCount * 100.0) / totalWithReview
                    : 0.0;

            String healthStatus = determineHealthStatus(crossTeamRate);

            return CollabCrossTeamData.builder()
                    .totalPrsWithReview(totalWithReview)
                    .crossTeamReviewCount(crossTeamCount)
                    .sameTeamOnlyCount(sameTeamOnlyCount)
                    .noReviewCount(noReviewCount)
                    .crossTeamRate(roundToOneDecimal(crossTeamRate))
                    .sameTeamOnlyRate(roundToOneDecimal(sameTeamRate))
                    .trend(TrendDirection.STABLE)
                    .benchmarkCrossTeamRate(BENCHMARK_CROSS_TEAM_RATE)
                    .healthStatus(healthStatus)
                    .uniqueTeamsCount(allTeams.size())
                    .build();
        } catch (Exception e) {
            log.error("Error building Cross-Team Reviews widget for analysis {}", request.getAnalysisId(), e);
            return CollabCrossTeamData.builder()
                    .totalPrsWithReview(0)
                    .healthStatus("UNKNOWN")
                    .benchmarkCrossTeamRate(BENCHMARK_CROSS_TEAM_RATE)
                    .build();
        }
    }

    /**
     * Extracts team from email address.
     * Examples:
     * - user@team.company.com -> "team"
     * - user@company.com -> "company"
     * - user@gmail.com -> "gmail"
     */
    private String extractTeam(String email) {
        if (email == null || !email.contains("@")) {
            return "unknown";
        }

        String domain = email.substring(email.indexOf('@') + 1).toLowerCase();
        String[] parts = domain.split("\\.");

        // If domain has subdomain (team.company.com), use first part
        // Otherwise use the domain name (company.com -> company)
        if (parts.length > 2) {
            return parts[0]; // team from team.company.com
        } else if (parts.length >= 1) {
            return parts[0]; // company from company.com
        }

        return "unknown";
    }

    private String determineHealthStatus(double crossTeamRate) {
        // Good: > 20%
        if (crossTeamRate >= BENCHMARK_CROSS_TEAM_RATE) {
            return "GOOD";
        }
        // Warning: 10-20%
        if (crossTeamRate >= 10) {
            return "WARNING";
        }
        // Critical: < 10%
        return "CRITICAL";
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.COLLAB_CROSS_TEAM_RATE.getTitle())
                .description(GitWidgetType.COLLAB_CROSS_TEAM_RATE.getDescription())
                .visualizationType("DONUT_CHART")
                .styleConfig(WidgetStyleFactory.crossTeamReviewsStyle())
                .build();
    }
}
