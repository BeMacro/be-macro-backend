package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Provider for WEEKEND_WORK bottleneck affected items.
 * Shows commits made during weekends.
 */
@Component
public class WeekendWorkProvider extends AbstractCommitRuleProvider {

    private static final String RULE_CODE = "WEEKEND_WORK";

    public WeekendWorkProvider(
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
                .filter(this::isWeekendCommit)
                .sorted((a, b) -> {
                    Instant dateA = a.getAuthorDate();
                    Instant dateB = b.getAuthorDate();
                    if (dateA == null) return 1;
                    if (dateB == null) return -1;
                    return dateB.compareTo(dateA);
                })
                .limit(50)
                .map(commit -> buildCommitAffectedItem(commit, "WARNING",
                        Map.of("dayOfWeek", getDayOfWeek(commit))))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(buildColumnDef("dayOfWeek", "Day of Week"));
    }

    private boolean isWeekendCommit(Commit commit) {
        Instant authorDate = commit.getAuthorDate();
        if (authorDate == null) {
            return false;
        }

        ZonedDateTime zdt = authorDate.atZone(ZoneId.systemDefault());
        DayOfWeek dayOfWeek = zdt.getDayOfWeek();

        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }

    private String getDayOfWeek(Commit commit) {
        Instant authorDate = commit.getAuthorDate();
        if (authorDate == null) {
            return null;
        }
        ZonedDateTime zdt = authorDate.atZone(ZoneId.systemDefault());
        return zdt.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }
}
