package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Provider for CONTINUOUS_WORK bottleneck affected items.
 * Shows developers who have been working continuously without breaks.
 */
@Component
public class ContinuousWorkProvider extends AbstractCommitRuleProvider {

    private static final String RULE_CODE = "CONTINUOUS_WORK";

    public ContinuousWorkProvider(DevelopmentAnalysisRepository analysisRepository,
                                  CommitRepository commitRepository,
                                  RuleEvaluationService ruleEvaluationService) {
        super(analysisRepository, commitRepository, ruleEvaluationService);
    }

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    protected double getDefaultWarningThreshold() {
        return 10.0;
    }

    @Override
    protected double getDefaultCriticalThreshold() {
        return 14.0;
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                buildColumnDef("date", "Date"),
                buildColumnDef("author", "Author"),
                buildColumnDef("consecutiveDays", "Consecutive Days"),
                buildColumnDef("commitsCount", "Commits in Period"),
                buildColumnDef("organization", "Organization")
        );
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(DevelopmentAnalysis analysis, List<Commit> commits, Thresholds thresholds) {
        Map<String, AuthorWorkPattern> authorPatterns = new HashMap<>();

        for (Commit commit : commits) {
            if (commit.getAuthor() == null || commit.getAuthorDate() == null) continue;

            String authorName = commit.getAuthor().name();
            if (authorName == null) continue;

            LocalDate commitDate = commit.getAuthorDate()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate();

            AuthorWorkPattern pattern = authorPatterns.computeIfAbsent(authorName,
                    k -> new AuthorWorkPattern(authorName, extractOrganization(commit)));

            pattern.workDays.add(commitDate);
            pattern.commitCount++;
        }

        return authorPatterns.values().stream()
                .peek(this::calculateMaxConsecutiveDays)
                .filter(pattern -> pattern.maxConsecutiveDays >= thresholds.warning())
                .sorted((a, b) -> Integer.compare(b.maxConsecutiveDays, a.maxConsecutiveDays))
                .limit(50)
                .map(pattern -> toAffectedItem(pattern, thresholds))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of();
    }

    // ==================== Inner Classes ====================

    private static class AuthorWorkPattern {
        String authorName;
        String organization;
        Set<LocalDate> workDays = new TreeSet<>();
        int commitCount = 0;
        int maxConsecutiveDays = 0;
        LocalDate consecutiveEndDate;

        AuthorWorkPattern(String authorName, String organization) {
            this.authorName = authorName;
            this.organization = organization;
        }
    }

    // ==================== Helpers ====================

    private void calculateMaxConsecutiveDays(AuthorWorkPattern pattern) {
        if (pattern.workDays.isEmpty()) {
            pattern.maxConsecutiveDays = 0;
            return;
        }

        TreeSet<LocalDate> sortedDays = new TreeSet<>(pattern.workDays);
        int currentStreak = 1;
        int maxStreak = 1;
        LocalDate maxStreakEndDate = sortedDays.first();
        LocalDate previousDay = null;

        for (LocalDate day : sortedDays) {
            if (previousDay != null) {
                if (day.equals(previousDay.plusDays(1))) {
                    currentStreak++;
                    if (currentStreak > maxStreak) {
                        maxStreak = currentStreak;
                        maxStreakEndDate = day;
                    }
                } else {
                    currentStreak = 1;
                }
            }
            previousDay = day;
        }

        pattern.maxConsecutiveDays = maxStreak;
        pattern.consecutiveEndDate = maxStreakEndDate;
    }

    private String extractOrganization(Commit commit) {
        String repoFullName = commit.getRepositoryFullName();
        if (repoFullName == null || !repoFullName.contains("/")) {
            return repoFullName != null ? repoFullName : "";
        }
        return repoFullName.substring(0, repoFullName.indexOf('/'));
    }

    private AffectedItemDto toAffectedItem(AuthorWorkPattern pattern, Thresholds thresholds) {
        String severity = pattern.maxConsecutiveDays >= thresholds.critical() ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("date", pattern.consecutiveEndDate != null ? pattern.consecutiveEndDate.toString() : null);
        metadata.put("author", pattern.authorName);
        metadata.put("consecutiveDays", pattern.maxConsecutiveDays);
        metadata.put("commitsCount", pattern.commitCount);
        metadata.put("organization", pattern.organization);

        return AffectedItemDto.builder()
                .id(pattern.authorName)
                .displayName(pattern.authorName)
                .subjectType("PERSON")
                .severity(severity)
                .metadata(metadata)
                .build();
    }
}
