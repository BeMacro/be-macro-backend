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
 * Provider for NO_REVIEWER bottleneck affected items.
 * Shows PRs with no reviewers assigned.
 */
@Component
public class NoReviewerProvider extends AbstractPrRuleProvider {

    public NoReviewerProvider(DevelopmentAnalysisRepository analysisRepository,
                              PullRequestRepository pullRequestRepository) {
        super(analysisRepository, pullRequestRepository);
    }

    @Override
    public String getRuleCode() {
        return "NO_REVIEWER";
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
                .filter(pr -> pr.reviewerCount() == 0)
                .sorted(Comparator.comparing(PullRequest::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(50)
                .map(pr -> buildPrAffectedItem(pr, "WARNING", Map.of(
                        "state", pr.getState() != null ? pr.getState().name() : "",
                        "reviewersCount", 0
                )))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("state", "State"),
                buildColumnDef("reviewersCount", "Reviewers")
        );
    }
}
