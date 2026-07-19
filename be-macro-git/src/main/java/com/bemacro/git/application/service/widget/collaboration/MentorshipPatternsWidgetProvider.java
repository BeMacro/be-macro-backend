package com.bemacro.git.application.service.widget.collaboration;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;
import com.bemacro.widget.domain.WidgetType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Provider for Mentorship Patterns widget.
 * Detects senior-to-junior review patterns by comparing activity levels
 * between reviewers and PR authors.
 */
@Slf4j
@Component
public class MentorshipPatternsWidgetProvider extends AbstractGitWidgetProvider<TableWidgetData> {

    private static final int MAX_RESULTS = 15;
    private static final int SENIORITY_ACTIVITY_MULTIPLIER = 2;

    public MentorshipPatternsWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.MENTORSHIP_PATTERNS;
    }

    @Override
    public TableWidgetData getData(WidgetRequest request) {
        return executeSafely(request, () -> {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return buildEmptyTable();
            }

            // Build activity map: email -> total PRs authored (proxy for seniority)
            Map<String, Integer> authorActivityMap = new HashMap<>();
            Map<String, String> emailToName = new HashMap<>();

            for (PullRequest pr : allPrs) {
                if (pr.getAuthor() == null) {
                    continue;
                }
                String authorEmail = pr.getAuthor().email().toLowerCase();
                emailToName.put(authorEmail, pr.getAuthor().name());
                authorActivityMap.merge(authorEmail, 1, Integer::sum);
            }

            // Build reviewer-author pair map: reviewerEmail -> (authorEmail -> reviewCount)
            Map<String, Map<String, Integer>> reviewPairMap = new HashMap<>();

            for (PullRequest pr : allPrs) {
                if (pr.getAuthor() == null) {
                    continue;
                }
                String authorEmail = pr.getAuthor().email().toLowerCase();

                for (PullRequestReview review : pr.getReviews()) {
                    if (review.getReviewer() == null) {
                        continue;
                    }
                    String reviewerEmail = review.getReviewer().email().toLowerCase();
                    emailToName.put(reviewerEmail, review.getReviewer().name());

                    // Skip self-reviews
                    if (authorEmail.equals(reviewerEmail)) {
                        continue;
                    }

                    reviewPairMap
                            .computeIfAbsent(reviewerEmail, k -> new HashMap<>())
                            .merge(authorEmail, 1, Integer::sum);
                }
            }

            // Detect mentorship patterns: reviewer has >= 2x activity of the author
            List<Map<String, Object>> mentorshipRows = new ArrayList<>();

            for (Map.Entry<String, Map<String, Integer>> reviewerEntry : reviewPairMap.entrySet()) {
                String reviewerEmail = reviewerEntry.getKey();
                int mentorActivity = authorActivityMap.getOrDefault(reviewerEmail, 0);

                for (Map.Entry<String, Integer> authorEntry : reviewerEntry.getValue().entrySet()) {
                    String authorEmail = authorEntry.getKey();
                    int reviewCount = authorEntry.getValue();
                    int menteeActivity = authorActivityMap.getOrDefault(authorEmail, 0);

                    // Reviewer must have significantly more activity to indicate mentorship
                    if (mentorActivity >= SENIORITY_ACTIVITY_MULTIPLIER * Math.max(menteeActivity, 1)) {
                        Map<String, Object> row = new HashMap<>();
                        row.put("mentor", emailToName.getOrDefault(reviewerEmail, reviewerEmail));
                        row.put("mentee", emailToName.getOrDefault(authorEmail, authorEmail));
                        row.put("reviewCount", reviewCount);
                        row.put("mentorActivity", mentorActivity);
                        row.put("menteeActivity", menteeActivity);
                        mentorshipRows.add(row);
                    }
                }
            }

            // Sort by review count descending, take top results
            mentorshipRows.sort(Comparator.<Map<String, Object>, Integer>comparing(
                    row -> (Integer) row.get("reviewCount")).reversed());

            List<Map<String, Object>> topRows = mentorshipRows.stream()
                    .limit(MAX_RESULTS)
                    .toList();

            return TableWidgetData.builder()
                    .rows(topRows)
                    .total(mentorshipRows.size())
                    .columns(buildColumns())
                    .build();
        }, () -> buildEmptyTable());
    }

    private List<ColumnDef> buildColumns() {
        return List.of(
                ColumnDef.builder().title("Mentor").dataIndex("mentor").key("mentor").sorter(true).build(),
                ColumnDef.builder().title("Mentee").dataIndex("mentee").key("mentee").sorter(true).build(),
                ColumnDef.builder().title("Review Count").dataIndex("reviewCount").key("reviewCount").sorter(true).build(),
                ColumnDef.builder().title("Mentor PRs").dataIndex("mentorActivity").key("mentorActivity").sorter(true).build(),
                ColumnDef.builder().title("Mentee PRs").dataIndex("menteeActivity").key("menteeActivity").sorter(true).build()
        );
    }

    private TableWidgetData buildEmptyTable() {
        return TableWidgetData.builder()
                .rows(List.of())
                .total(0)
                .columns(buildColumns())
                .build();
    }
}
