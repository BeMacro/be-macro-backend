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
 * Provider for POOR_COMMIT_MSG bottleneck affected items.
 * Shows commits with poor quality commit messages.
 */
@Component
public class PoorCommitMsgProvider extends AbstractCommitRuleProvider {

    private static final String RULE_CODE = "POOR_COMMIT_MSG";

    private static final Pattern POOR_MSG_PATTERN = Pattern.compile(
            "^(fix|wip|temp|test|update|change|modify|edit|work in progress|fixup!|squash!|todo|asdf|xxx|zzz|\\.|\\.\\.\\.)$",
            Pattern.CASE_INSENSITIVE
    );
    private static final int MIN_MESSAGE_LENGTH = 10;

    public PoorCommitMsgProvider(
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
                .filter(commit -> !commit.isRevertCommit())
                .filter(this::hasPoorMessage)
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

    private boolean hasPoorMessage(Commit commit) {
        String message = commit.getMessage();
        if (message == null || message.isBlank()) {
            return true;
        }

        String firstLine = message.split("\n")[0].trim();

        if (firstLine.length() < MIN_MESSAGE_LENGTH) {
            return true;
        }

        return POOR_MSG_PATTERN.matcher(firstLine).matches();
    }
}
