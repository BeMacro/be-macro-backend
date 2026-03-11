package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Provider for NO_CROSS_TEAM_REVIEW bottleneck affected items.
 * Shows PRs that were reviewed only by team members (no external reviewers).
 */
@Component
public class NoCrossTeamReviewProvider extends AbstractPrRuleProvider {

    public NoCrossTeamReviewProvider(DevelopmentAnalysisRepository analysisRepository,
                                     PullRequestRepository pullRequestRepository) {
        super(analysisRepository, pullRequestRepository);
    }

    @Override
    public String getRuleCode() {
        return "NO_CROSS_TEAM_REVIEW";
    }

    @Override
    protected double getDefaultWarningThreshold() {
        return 0;
    }

    @Override
    protected double getDefaultCriticalThreshold() {
        return 0;
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(List<PullRequest> prs, Thresholds thresholds) {
        return prs.stream()
                .filter(pr -> pr.getMergedAt() != null)
                .filter(this::hasNoCrossTeamReview)
                .sorted(Comparator.comparing(PullRequest::getMergedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(50)
                .map(pr -> {
                    String authorTeam = pr.getAuthor() != null ? extractTeam(pr.getAuthor().email()) : null;
                    return buildPrAffectedItem(pr, "WARNING", Map.of(
                            "authorTeam", authorTeam != null ? authorTeam : "",
                            "reviewers", getReviewers(pr)
                    ));
                })
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("authorTeam", "Author Team"),
                buildColumnDef("reviewers", "Reviewers")
        );
    }

    private boolean hasNoCrossTeamReview(PullRequest pr) {
        if (pr.getAuthor() == null || pr.getReviews().isEmpty()) {
            return false;
        }

        String authorTeam = extractTeam(pr.getAuthor().email());
        if (authorTeam == null) {
            return false;
        }

        return pr.getReviews().stream()
                .filter(r -> r.getReviewer() != null)
                .map(r -> extractTeam(r.getReviewer().email()))
                .filter(team -> team != null)
                .allMatch(team -> team.equalsIgnoreCase(authorTeam));
    }

    private String extractTeam(String email) {
        if (email == null) return null;
        int atIndex = email.indexOf('@');
        if (atIndex < 0) return null;
        String domain = email.substring(atIndex + 1);
        int dotIndex = domain.indexOf('.');
        return dotIndex > 0 ? domain.substring(0, dotIndex) : domain;
    }

    private String getReviewers(PullRequest pr) {
        return pr.getReviews().stream()
                .filter(r -> r.getReviewer() != null)
                .map(r -> r.getReviewer().name())
                .filter(name -> name != null)
                .distinct()
                .collect(Collectors.joining(", "));
    }
}
