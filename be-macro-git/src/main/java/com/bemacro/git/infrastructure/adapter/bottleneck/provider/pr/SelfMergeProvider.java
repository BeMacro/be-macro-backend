package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Provider for SELF_MERGE bottleneck affected items.
 * Shows PRs where the author merged their own PR.
 */
@Component
public class SelfMergeProvider extends AbstractPrRuleProvider {

    public SelfMergeProvider(DevelopmentAnalysisRepository analysisRepository,
                             PullRequestRepository pullRequestRepository) {
        super(analysisRepository, pullRequestRepository);
    }

    @Override
    public String getRuleCode() {
        return "SELF_MERGE";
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
                .filter(this::isSelfMerge)
                .sorted(Comparator.comparing(PullRequest::getMergedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(50)
                .map(pr -> buildPrAffectedItem(pr, "WARNING", Map.of(
                        "mergedBy", pr.getMergedBy() != null ? pr.getMergedBy() : "",
                        "mergedDate", pr.getMergedAt() != null ? pr.getMergedAt().toString() : ""
                )))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("mergedBy", "Merged By"),
                buildColumnDef("mergedDate", "Merged Date")
        );
    }

    private boolean isSelfMerge(PullRequest pr) {
        if (pr.getAuthor() == null || pr.getMergedBy() == null) {
            return false;
        }
        String authorName = pr.getAuthor().name();
        return authorName != null && authorName.equalsIgnoreCase(pr.getMergedBy());
    }
}
