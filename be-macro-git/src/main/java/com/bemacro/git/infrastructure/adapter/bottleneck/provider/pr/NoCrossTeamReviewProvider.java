package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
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
import java.util.stream.Collectors;

/**
 * Provider for NO_CROSS_TEAM_REVIEW bottleneck affected items.
 * Shows PRs that were reviewed only by team members (no external reviewers).
 */
@Component
@RequiredArgsConstructor
public class NoCrossTeamReviewProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "NO_CROSS_TEAM_REVIEW";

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
                .filter(this::hasNoCrossTeamReview)
                .sorted((a, b) -> {
                    Instant mergedA = a.getMergedAt();
                    Instant mergedB = b.getMergedAt();
                    if (mergedA == null) return 1;
                    if (mergedB == null) return -1;
                    return mergedB.compareTo(mergedA);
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
                        .title("Author Team")
                        .dataIndex("authorTeam")
                        .key("authorTeam")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Reviewers")
                        .dataIndex("reviewers")
                        .key("reviewers")
                        .sorter(true)
                        .build()
        );
    }

    private boolean hasNoCrossTeamReview(PullRequest pr) {
        if (pr.getAuthor() == null || pr.getReviews().isEmpty()) {
            return false;
        }

        String authorTeam = extractTeam(pr.getAuthor().email());
        if (authorTeam == null) {
            return false;
        }

        // Check if all reviewers are from the same team
        return pr.getReviews().stream()
                .filter(r -> r.getReviewer() != null)
                .map(r -> extractTeam(r.getReviewer().email()))
                .filter(team -> team != null)
                .allMatch(team -> team.equalsIgnoreCase(authorTeam));
    }

    private String extractTeam(String email) {
        if (email == null) return null;
        // Extract domain or organization from email
        // e.g., "user@team.company.com" -> "team"
        // This is a simplified approach - real implementation may use team assignments
        int atIndex = email.indexOf('@');
        if (atIndex < 0) return null;
        String domain = email.substring(atIndex + 1);
        int dotIndex = domain.indexOf('.');
        return dotIndex > 0 ? domain.substring(0, dotIndex) : domain;
    }

    private String getReviewers(PullRequest pr) {
        return pr.getReviews().stream()
                .filter(r -> r.getReviewer() != null)
                .map(r -> r.getReviewer().name())
                .filter(name -> name != null)
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private AffectedItemDto toAffectedItem(PullRequest pr) {
        String authorTeam = pr.getAuthor() != null ? extractTeam(pr.getAuthor().email()) : null;

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("number", pr.getNumber());
        metadata.put("title", pr.getTitle());
        metadata.put("author", pr.getAuthor() != null ? pr.getAuthor().name() : null);
        metadata.put("createdAt", pr.getCreatedAt() != null ? pr.getCreatedAt().toString() : null);
        metadata.put("authorTeam", authorTeam);
        metadata.put("reviewers", getReviewers(pr));

        String displayName = pr.getTitle() != null
                ? (pr.getTitle().length() > 80 ? pr.getTitle().substring(0, 77) + "..." : pr.getTitle())
                : "#" + pr.getNumber();

        return AffectedItemDto.builder()
                .id(pr.getId() != null ? pr.getId().toString() : null)
                .displayName(displayName)
                .url(pr.getWebUrl())
                .subjectType("PR")
                .severity("WARNING")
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
