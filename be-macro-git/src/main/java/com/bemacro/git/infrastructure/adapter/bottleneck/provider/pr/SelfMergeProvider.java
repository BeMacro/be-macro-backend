package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckAffectedItemsProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for SELF_MERGE bottleneck affected items.
 * Shows PRs where the author merged their own PR.
 */
@Component
@RequiredArgsConstructor
public class SelfMergeProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "SELF_MERGE";

    private final DevelopmentAnalysisRepository analysisRepository;
    private final PullRequestRepository pullRequestRepository;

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

        List<PullRequest> prs = getPullRequestsForAnalysis(analysis, rangeStart, rangeEnd);

        return prs.stream()
                .filter(pr -> pr.getMergedAt() != null) // Only merged PRs
                .filter(pr -> isSelfMerge(pr))
                .sorted((a, b) -> {
                    Instant mergedA = a.getMergedAt();
                    Instant mergedB = b.getMergedAt();
                    if (mergedA == null) return 1;
                    if (mergedB == null) return -1;
                    return mergedB.compareTo(mergedA); // Most recent first
                })
                .limit(50)
                .map(this::toAffectedItem)
                .toList();
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                TableWidgetData.ColumnDef.builder()
                        .title("Created")
                        .dataIndex("createdAt")
                        .key("createdAt")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("PR")
                        .dataIndex("number")
                        .key("number")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Title")
                        .dataIndex("title")
                        .key("title")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Author")
                        .dataIndex("author")
                        .key("author")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Merged By")
                        .dataIndex("mergedBy")
                        .key("mergedBy")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Merged Date")
                        .dataIndex("mergedDate")
                        .key("mergedDate")
                        .sorter(true)
                        .build()
        );
    }

    private boolean isSelfMerge(PullRequest pr) {
        if (pr.getAuthor() == null || pr.getMergedBy() == null) {
            return false;
        }
        String authorName = pr.getAuthor().name();
        String mergedBy = pr.getMergedBy();
        return authorName != null && authorName.equalsIgnoreCase(mergedBy);
    }

    private AffectedItemDto toAffectedItem(PullRequest pr) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("number", pr.getNumber());
        metadata.put("title", pr.getTitle());
        metadata.put("author", pr.getAuthor() != null ? pr.getAuthor().name() : null);
        metadata.put("createdAt", pr.getCreatedAt() != null ? pr.getCreatedAt().toString() : null);
        metadata.put("mergedBy", pr.getMergedBy());
        metadata.put("mergedDate", pr.getMergedAt() != null ? pr.getMergedAt().toString() : null);

        String displayName = pr.getTitle() != null
                ? (pr.getTitle().length() > 80 ? pr.getTitle().substring(0, 77) + "..." : pr.getTitle())
                : "#" + pr.getNumber();

        return AffectedItemDto.builder()
                .id(pr.getId() != null ? pr.getId().toString() : null)
                .displayName(displayName)
                .url(pr.getWebUrl())
                .subjectType("PR")
                .severity("WARNING") // Self-merge is typically a warning
                .metadata(metadata)
                .build();
    }

    private List<PullRequest> getPullRequestsForAnalysis(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .createdAtFrom(rangeStart)
                .createdAtTo(rangeEnd)
                .build();

        return pullRequestRepository.find(criteria, Pageable.unpaged()).getContent();
    }
}
