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

/**
 * Provider for SINGLE_REVIEWER bottleneck affected items.
 * Shows PRs that were reviewed by only one person.
 */
@Component
public class SingleReviewerProvider extends AbstractPrRuleProvider {

    public SingleReviewerProvider(DevelopmentAnalysisRepository analysisRepository,
                                  PullRequestRepository pullRequestRepository) {
        super(analysisRepository, pullRequestRepository);
    }

    @Override
    public String getRuleCode() {
        return "SINGLE_REVIEWER";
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
                .filter(pr -> pr.reviewerCount() == 1)
                .sorted(Comparator.comparing(PullRequest::getMergedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(50)
                .map(pr -> buildPrAffectedItem(pr, "WARNING", Map.of(
                        "reviewer", getSingleReviewer(pr) != null ? getSingleReviewer(pr) : ""
                )))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(buildColumnDef("reviewer", "Reviewer"));
    }

    private String getSingleReviewer(PullRequest pr) {
        return pr.getReviews().stream()
                .map(r -> r.getReviewer() != null ? r.getReviewer().name() : null)
                .filter(name -> name != null)
                .findFirst()
                .orElse(null);
    }
}
