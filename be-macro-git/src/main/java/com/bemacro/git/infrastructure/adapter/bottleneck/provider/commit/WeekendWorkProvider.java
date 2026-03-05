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

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for WEEKEND_WORK bottleneck affected items.
 * Shows commits made during weekends.
 */
@Component
@RequiredArgsConstructor
public class WeekendWorkProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "WEEKEND_WORK";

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
                .filter(this::isWeekendCommit)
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
                        .title("Day of Week")
                        .dataIndex("dayOfWeek")
                        .key("dayOfWeek")
                        .sorter(true)
                        .build()
        );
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

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("sha", sha);
        metadata.put("shortSha", shortSha);
        metadata.put("message", commit.getMessage());
        metadata.put("author", commit.getAuthor() != null ? commit.getAuthor().name() : null);
        metadata.put("date", commit.getAuthorDate() != null ? commit.getAuthorDate().toString() : null);
        metadata.put("organization", organization);
        metadata.put("repository", repository);
        metadata.put("dayOfWeek", getDayOfWeek(commit));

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
                .severity("WARNING")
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
