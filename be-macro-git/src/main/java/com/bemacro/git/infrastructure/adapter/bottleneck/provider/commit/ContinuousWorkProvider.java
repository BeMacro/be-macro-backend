package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckAffectedItemsProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Provider for CONTINUOUS_WORK bottleneck affected items.
 * Shows developers who have been working continuously without breaks.
 */
@Component
@RequiredArgsConstructor
public class ContinuousWorkProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "CONTINUOUS_WORK";
    private static final double DEFAULT_WARNING_THRESHOLD = 10.0; // 10 consecutive days
    private static final double DEFAULT_CRITICAL_THRESHOLD = 14.0; // 14 consecutive days

    private final DevelopmentAnalysisRepository analysisRepository;
    private final CommitRepository commitRepository;
    private final RuleEvaluationService ruleEvaluationService;

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId).orElse(null);
        if (analysis == null) {
            return List.of();
        }

        Thresholds thresholds = getThresholds(analysisId);
        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        // Aggregate commits by author and track work days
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

        // Calculate consecutive days for each author
        return authorPatterns.values().stream()
                .peek(this::calculateMaxConsecutiveDays)
                .filter(pattern -> pattern.maxConsecutiveDays >= thresholds.warning)
                .sorted((a, b) -> Integer.compare(b.maxConsecutiveDays, a.maxConsecutiveDays))
                .limit(50)
                .map(pattern -> toAffectedItem(pattern, thresholds))
                .toList();
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                TableWidgetData.ColumnDef.builder()
                        .title("Date")
                        .dataIndex("date")
                        .key("date")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Author")
                        .dataIndex("author")
                        .key("author")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Consecutive Days")
                        .dataIndex("consecutiveDays")
                        .key("consecutiveDays")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Commits in Period")
                        .dataIndex("commitsCount")
                        .key("commitsCount")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Organization")
                        .dataIndex("organization")
                        .key("organization")
                        .sorter(true)
                        .build()
        );
    }

    private record Thresholds(double warning, double critical) {}

    private Thresholds getThresholds(UUID analysisId) {
        var ruleOpt = ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", analysisId).stream()
                .filter(r -> RULE_CODE.equals(r.getRule().getCode()))
                .findFirst();

        double warning = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveWarningThreshold)
                .orElse(DEFAULT_WARNING_THRESHOLD);
        double critical = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveCriticalThreshold)
                .orElse(DEFAULT_CRITICAL_THRESHOLD);

        return new Thresholds(warning, critical);
    }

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
        if (commit.getRepositoryFullName() != null && commit.getRepositoryFullName().contains("/")) {
            return commit.getRepositoryFullName().split("/", 2)[0];
        }
        return null;
    }

    private AffectedItemDto toAffectedItem(AuthorWorkPattern pattern, Thresholds thresholds) {
        String severity = pattern.maxConsecutiveDays >= thresholds.critical ? "CRITICAL" : "WARNING";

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

    private List<Commit> getCommitsForAnalysis(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        CommitFilterCriteria.CommitFilterCriteriaBuilder builder = CommitFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .authorDateFrom(rangeStart)
                .authorDateTo(rangeEnd);

        String selectionMode = analysis.getSelectionMode();
        if ("SINGLE_REPO".equals(selectionMode) ||
                (selectionMode == null && analysis.getRepositoryFullName() != null
                        && !"*".equals(analysis.getRepositoryFullName()))) {
            builder.repositoryFullName(analysis.getRepositoryFullName());
        } else if ("FILTER_BY_ORG".equals(selectionMode) && analysis.getOrganization() != null) {
            builder.repositoryFullNamePrefix(analysis.getOrganization() + "/");
        }

        return commitRepository.find(builder.build(), Pageable.unpaged()).getContent();
    }
}
