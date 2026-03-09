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
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Provider for AFTER_HOURS bottleneck affected items.
 * Shows commits made outside of normal working hours.
 */
@Component
public class AfterHoursProvider extends AbstractCommitRuleProvider {

    private static final String RULE_CODE = "AFTER_HOURS";
    private static final int WORK_START_HOUR = 9;
    private static final int WORK_END_HOUR = 18;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    public AfterHoursProvider(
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
                .filter(this::isAfterHours)
                .sorted((a, b) -> {
                    Instant dateA = a.getAuthorDate();
                    Instant dateB = b.getAuthorDate();
                    if (dateA == null) return 1;
                    if (dateB == null) return -1;
                    return dateB.compareTo(dateA);
                })
                .limit(50)
                .map(commit -> {
                    String severity = isLateNight(commit) ? "CRITICAL" : "WARNING";
                    return buildCommitAffectedItem(commit, severity,
                            Map.of("commitTime", getCommitTime(commit)));
                })
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(buildColumnDef("commitTime", "Commit Time"));
    }

    private boolean isAfterHours(Commit commit) {
        Instant authorDate = commit.getAuthorDate();
        if (authorDate == null) {
            return false;
        }

        ZonedDateTime zdt = authorDate.atZone(ZoneId.systemDefault());
        int hour = zdt.getHour();

        return hour < WORK_START_HOUR || hour >= WORK_END_HOUR;
    }

    private boolean isLateNight(Commit commit) {
        Instant authorDate = commit.getAuthorDate();
        if (authorDate == null) {
            return false;
        }
        ZonedDateTime zdt = authorDate.atZone(ZoneId.systemDefault());
        int hour = zdt.getHour();
        // Late night is after 10 PM or before 6 AM
        return hour >= 22 || hour < 6;
    }

    private String getCommitTime(Commit commit) {
        Instant authorDate = commit.getAuthorDate();
        if (authorDate == null) {
            return null;
        }
        ZonedDateTime zdt = authorDate.atZone(ZoneId.systemDefault());
        return zdt.format(TIME_FORMATTER);
    }
}
