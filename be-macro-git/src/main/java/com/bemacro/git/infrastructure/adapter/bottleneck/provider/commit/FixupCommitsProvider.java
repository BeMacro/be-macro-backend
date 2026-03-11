package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Provider for FIXUP_COMMITS bottleneck affected items.
 * Shows commits that appear to be fixup commits that should have been squashed.
 */
@Component
public class FixupCommitsProvider extends AbstractCommitRuleProvider {

    private static final String RULE_CODE = "FIXUP_COMMITS";

    private static final Pattern FIXUP_PATTERN = Pattern.compile(
            "^(fixup!|squash!|amend|fix typo|fix build|lint fix|linting|formatting|style fix|whitespace|code review|review fix|pr feedback|address comment|nit|oops|forgot|missing|typo|format|cleanup).*",
            Pattern.CASE_INSENSITIVE
    );

    public FixupCommitsProvider(
            DevelopmentAnalysisRepository analysisRepository,
            CommitRepository commitRepository) {
        super(analysisRepository, commitRepository);
    }

    @Override
    public String getRuleCode() {
        return RULE_CODE;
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
    protected List<AffectedItemDto> evaluateAndCollect(
            DevelopmentAnalysis analysis, List<Commit> commits, Thresholds thresholds) {
        return commits.stream()
                .filter(commit -> !commit.isMergeCommit())
                .filter(this::isFixupCommit)
                .sorted((a, b) -> {
                    Instant dateA = a.getAuthorDate();
                    Instant dateB = b.getAuthorDate();
                    if (dateA == null) return 1;
                    if (dateB == null) return -1;
                    return dateB.compareTo(dateA);
                })
                .limit(50)
                .map(commit -> buildCommitAffectedItem(commit, "WARNING", Map.of()))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of();
    }

    private boolean isFixupCommit(Commit commit) {
        String message = commit.getMessage();
        if (message == null || message.isBlank()) {
            return false;
        }

        String firstLine = message.split("\n")[0].trim();
        return FIXUP_PATTERN.matcher(firstLine).matches();
    }
}
