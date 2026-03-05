package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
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
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for AFTER_HOURS bottleneck affected items.
 * Shows commits made outside of normal working hours.
 */
@Component
@RequiredArgsConstructor
public class AfterHoursProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "AFTER_HOURS";
    private static final int WORK_START_HOUR = 9; // 9 AM
    private static final int WORK_END_HOUR = 18; // 6 PM
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final DevelopmentAnalysisRepository analysisRepository;
    private final CommitRepository commitRepository;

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

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        return commits.stream()
                .filter(c -> !c.isMergeCommit()) // Exclude merge commits
                .filter(this::isAfterHours)
                .sorted((a, b) -> {
                    Instant dateA = a.getAuthorDate();
                    Instant dateB = b.getAuthorDate();
                    if (dateA == null) return 1;
                    if (dateB == null) return -1;
                    return dateB.compareTo(dateA); // Most recent first
                })
                .limit(50)
                .map(this::toAffectedItem)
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
                        .title("SHA")
                        .dataIndex("shortSha")
                        .key("sha")
                        .sorter(false)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Message")
                        .dataIndex("message")
                        .key("message")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Author")
                        .dataIndex("author")
                        .key("author")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Organization")
                        .dataIndex("organization")
                        .key("organization")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Repository")
                        .dataIndex("repository")
                        .key("repository")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Commit Time")
                        .dataIndex("commitTime")
                        .key("commitTime")
                        .sorter(true)
                        .build()
        );
    }

    private boolean isAfterHours(Commit commit) {
        Instant authorDate = commit.getAuthorDate();
        if (authorDate == null) {
            return false;
        }

        // Convert to local time (UTC by default, ideally should use author's timezone)
        ZonedDateTime zdt = authorDate.atZone(ZoneId.systemDefault());
        int hour = zdt.getHour();

        // Check if outside working hours (before 9 AM or after 6 PM)
        return hour < WORK_START_HOUR || hour >= WORK_END_HOUR;
    }

    private String getCommitTime(Commit commit) {
        Instant authorDate = commit.getAuthorDate();
        if (authorDate == null) {
            return null;
        }
        ZonedDateTime zdt = authorDate.atZone(ZoneId.systemDefault());
        return zdt.format(TIME_FORMATTER);
    }

    private AffectedItemDto toAffectedItem(Commit commit) {
        String sha = commit.getId() != null ? commit.getId().value() : null;
        String shortSha = commit.shortSha();

        // Parse organization and repository from repositoryFullName
        String organization = null;
        String repository = null;
        if (commit.getRepositoryFullName() != null && commit.getRepositoryFullName().contains("/")) {
            String[] parts = commit.getRepositoryFullName().split("/", 2);
            organization = parts[0];
            repository = parts[1];
        }

        // Determine severity based on time
        String commitTime = getCommitTime(commit);
        String severity = isLateNight(commit) ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("sha", sha);
        metadata.put("shortSha", shortSha);
        metadata.put("message", commit.getMessage());
        metadata.put("author", commit.getAuthor() != null ? commit.getAuthor().name() : null);
        metadata.put("date", commit.getAuthorDate() != null ? commit.getAuthorDate().toString() : null);
        metadata.put("organization", organization);
        metadata.put("repository", repository);
        metadata.put("commitTime", commitTime);

        String displayName = commit.getMessage() != null
                ? (commit.getMessage().length() > 80
                ? commit.getMessage().substring(0, 77) + "..."
                : commit.getMessage())
                : (shortSha != null ? shortSha : "unknown");

        return AffectedItemDto.builder()
                .id(sha)
                .displayName(displayName)
                .url(commit.getWebUrl())
                .subjectType("COMMIT")
                .severity(severity)
                .metadata(metadata)
                .build();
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
