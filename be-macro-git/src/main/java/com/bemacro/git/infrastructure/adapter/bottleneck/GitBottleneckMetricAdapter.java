package com.bemacro.git.infrastructure.adapter.bottleneck;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.RuleEvaluationResult;
import com.bemacro.bottleneck.application.port.input.BottleneckMetricPort;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.i18n.BottleneckMessageResolver;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Git module's implementation of BottleneckMetricPort.
 *
 * This adapter evaluates bottleneck rules using Git domain data (PRs, commits).
 * Each rule evaluation method calculates metrics and generates domain-specific root causes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GitBottleneckMetricAdapter implements BottleneckMetricPort {

    private final DevelopmentAnalysisRepository analysisRepository;
    private final PullRequestRepository pullRequestRepository;
    private final CommitRepository commitRepository;
    private final DevelopmentAnalysisSettingsService settingsService;
    private final RuleEvaluationService ruleEvaluationService;
    private final BottleneckMessageResolver messageResolver;
    private final CommitMetricsCalculator commitMetricsCalculator;

    private static final String CONTEXT_TYPE = "DEVELOPMENT";

    // All supported rule codes for Git module
    private static final Set<String> SUPPORTED_RULES = Set.of(
            // PR Bottlenecks
            "SLOW_PICKUP", "LONG_REVIEW", "OVERSIZED_PR", "PING_PONG", "STALE_PR",
            // PR Quality
            "TOO_MANY_FILES", "SELF_MERGE", "NO_REVIEWER", "HIGH_REWORK",
            // Review Quality
            "REVIEWER_OVERLOAD", "RUBBER_STAMP", "SINGLE_REVIEWER", "QUICK_MERGE",
            "NO_CROSS_TEAM_REVIEW", "UNRESOLVED_THREADS", "SLOW_AUTHOR_RESPONSE",
            // Commit Bottlenecks
            "HIGH_CHURN", "LARGE_COMMITS", "HOT_FILES",
            // Commit Quality
            "POOR_COMMIT_MSG", "FIXUP_COMMITS",
            // Developer Wellbeing
            "AFTER_HOURS", "WEEKEND_WORK", "CONTINUOUS_WORK",
            // Knowledge & Risk
            "KNOWLEDGE_ISLAND", "LOW_OWNERSHIP", "FORMER_CONTRIBUTOR"
    );

    @Override
    public String getContextType() {
        return CONTEXT_TYPE;
    }

    @Override
    public Set<String> getSupportedRuleCodes() {
        return SUPPORTED_RULES;
    }

    @Override
    public RuleEvaluationResult evaluateRule(UUID contextId, AtomicRule rule, Instant rangeStart, Instant rangeEnd) {
        String ruleCode = rule.getCode();
        log.debug("Evaluating rule {} for context {}", ruleCode, contextId);

        // Get analysis and settings
        DevelopmentAnalysis analysis = analysisRepository.findById(contextId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + contextId));
        DevelopmentAnalysisSettingsSnapshot settings = settingsService.getSettings(contextId);

        // Get effective thresholds
        AtomicRuleWithSelection ruleWithSelection =
                ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", contextId).stream()
                        .filter(r -> r.getRule().getCode().equals(ruleCode))
                        .findFirst()
                        .orElse(null);

        if (ruleWithSelection == null) {
            return RuleEvaluationResult.noBottleneck();
        }

        Double threshold = ruleWithSelection.getEffectiveThreshold();
        Double warningThreshold = ruleWithSelection.getEffectiveWarningThreshold();
        Double criticalThreshold = ruleWithSelection.getEffectiveCriticalThreshold();

        // Get data based on rule type
        return switch (ruleCode) {
            // PR Bottlenecks
            case "SLOW_PICKUP" -> evaluateSlowPickup(analysis, rangeStart, rangeEnd, threshold, criticalThreshold);
            case "LONG_REVIEW" -> evaluateLongReview(analysis, rangeStart, rangeEnd, threshold, criticalThreshold);
            case "OVERSIZED_PR" -> evaluateOversizedPr(analysis, rangeStart, rangeEnd, settings, threshold);
            case "PING_PONG" -> evaluatePingPong(analysis, rangeStart, rangeEnd, warningThreshold, criticalThreshold);
            case "STALE_PR" -> evaluateStalePr(analysis, rangeStart, rangeEnd, warningThreshold, criticalThreshold);
            // PR Quality
            case "TOO_MANY_FILES" -> evaluateTooManyFiles(analysis, rangeStart, rangeEnd, warningThreshold, criticalThreshold);
            case "SELF_MERGE" -> evaluateSelfMerge(analysis, rangeStart, rangeEnd);
            case "NO_REVIEWER" -> evaluateNoReviewer(analysis, rangeStart, rangeEnd);
            case "SINGLE_REVIEWER" -> evaluateSingleReviewer(analysis, rangeStart, rangeEnd);
            // Commit Bottlenecks
            case "LARGE_COMMITS" -> evaluateLargeCommits(analysis, rangeStart, rangeEnd, settings, warningThreshold, criticalThreshold);
            case "HIGH_CHURN" -> evaluateHighChurn(analysis, rangeStart, rangeEnd, settings, warningThreshold, criticalThreshold);
            case "HOT_FILES" -> evaluateHotFiles(analysis, rangeStart, rangeEnd, warningThreshold);
            case "POOR_COMMIT_MSG" -> evaluatePoorCommitMessages(analysis, rangeStart, rangeEnd, settings, warningThreshold, criticalThreshold);
            // Developer Wellbeing
            case "AFTER_HOURS" -> evaluateAfterHours(analysis, rangeStart, rangeEnd, warningThreshold, criticalThreshold);
            case "WEEKEND_WORK" -> evaluateWeekendWork(analysis, rangeStart, rangeEnd, warningThreshold, criticalThreshold);
            // Default - not yet implemented
            default -> {
                log.debug("Rule {} evaluation not yet implemented in adapter", ruleCode);
                yield RuleEvaluationResult.noBottleneck();
            }
        };
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID contextId, String ruleCode, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(contextId)
                .orElse(null);
        if (analysis == null) {
            return List.of();
        }

        DevelopmentAnalysisSettingsSnapshot settings = settingsService.getSettings(contextId);
        AtomicRuleWithSelection ruleWithSelection =
                ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", contextId).stream()
                        .filter(r -> r.getRule().getCode().equals(ruleCode))
                        .findFirst()
                        .orElse(null);

        Double threshold = ruleWithSelection != null ? ruleWithSelection.getEffectiveThreshold() : null;
        Double warningThreshold = ruleWithSelection != null ? ruleWithSelection.getEffectiveWarningThreshold() : null;

        return switch (ruleCode) {
            // PR Bottlenecks
            case "SLOW_PICKUP" -> getAffectedPrsSlowPickup(analysis, rangeStart, rangeEnd, threshold);
            case "LONG_REVIEW" -> getAffectedPrsLongReview(analysis, rangeStart, rangeEnd, threshold);
            case "OVERSIZED_PR" -> getAffectedPrsOversized(analysis, rangeStart, rangeEnd);
            case "PING_PONG" -> getAffectedPrsPingPong(analysis, rangeStart, rangeEnd, warningThreshold);
            case "STALE_PR" -> getAffectedPrsStale(analysis, rangeStart, rangeEnd, warningThreshold);
            case "TOO_MANY_FILES" -> getAffectedPrsTooManyFiles(analysis, rangeStart, rangeEnd, warningThreshold);
            case "SELF_MERGE" -> getAffectedPrsSelfMerge(analysis, rangeStart, rangeEnd);
            case "NO_REVIEWER" -> getAffectedPrsNoReviewer(analysis, rangeStart, rangeEnd);
            case "SINGLE_REVIEWER" -> getAffectedPrsSingleReviewer(analysis, rangeStart, rangeEnd);
            // Commit Bottlenecks
            case "LARGE_COMMITS" -> getAffectedCommitsLarge(analysis, rangeStart, rangeEnd, settings, warningThreshold);
            case "HIGH_CHURN" -> getAffectedCommitsHighChurn(analysis, rangeStart, rangeEnd, settings, warningThreshold);
            case "HOT_FILES" -> getAffectedFilesHot(analysis, rangeStart, rangeEnd, warningThreshold);
            case "POOR_COMMIT_MSG" -> getAffectedCommitsPoorMsg(analysis, rangeStart, rangeEnd, settings, warningThreshold);
            case "AFTER_HOURS" -> getAffectedCommitsAfterHours(analysis, rangeStart, rangeEnd);
            case "WEEKEND_WORK" -> getAffectedCommitsWeekend(analysis, rangeStart, rangeEnd);
            default -> List.of();
        };
    }

    // ==================== Affected Items Getters ====================

    private List<AffectedItemDto> getAffectedPrsSlowPickup(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd, Double threshold) {
        if (threshold == null) return List.of();
        return getPrsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> {
                    Double pickupHours = pr.getComputedMetrics().timeToFirstReviewHours();
                    return pickupHours != null && pickupHours > threshold;
                })
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedPrsLongReview(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd, Double threshold) {
        if (threshold == null) return List.of();
        return getPrsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> {
                    Double totalHours = pr.getComputedMetrics().timeToMergeHours();
                    return totalHours != null && totalHours > threshold;
                })
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedPrsOversized(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        return getPrsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> pr.getComputedMetrics().isOversized())
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedPrsPingPong(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd, Double threshold) {
        if (threshold == null) return List.of();
        return getPrsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> pr.getComputedMetrics().reviewRounds() >= threshold)
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedPrsStale(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd, Double threshold) {
        if (threshold == null) return List.of();
        Instant now = Instant.now();
        return getPrsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(pr -> pr.getMergedAt() == null && pr.getClosedAt() == null)
                .filter(pr -> {
                    Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();
                    long daysSinceActivity = ChronoUnit.DAYS.between(lastActivity, now);
                    return daysSinceActivity >= threshold;
                })
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedPrsTooManyFiles(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd, Double threshold) {
        if (threshold == null) return List.of();
        return getPrsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> pr.getComputedMetrics().filesChanged() >= threshold)
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedPrsSelfMerge(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        return getPrsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(pr -> pr.getMergedAt() != null)
                .filter(pr -> pr.getMergedBy() != null && pr.getAuthor() != null)
                .filter(pr -> pr.getMergedBy().equals(pr.getAuthor().name()) ||
                        pr.getMergedBy().equals(pr.getAuthor().email()))
                .filter(pr -> CollectionUtils.isEmpty(pr.getReviews()))
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedPrsNoReviewer(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        return getPrsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(pr -> pr.getMergedAt() != null)
                .filter(pr -> CollectionUtils.isEmpty(pr.getReviews()))
                .filter(pr -> pr.reviewerCount() == 0)
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedPrsSingleReviewer(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        return getPrsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(pr -> pr.getMergedAt() != null)
                .filter(pr -> CollectionUtils.isNotEmpty(pr.getReviews()))
                .filter(pr -> pr.reviewerCount() == 1)
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedCommitsLarge(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            DevelopmentAnalysisSettingsSnapshot settings, Double threshold) {
        if (threshold == null) return List.of();
        return getCommitsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(c -> {
                    var metrics = commitMetricsCalculator.calculate(c, settings);
                    int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                    return totalLines >= threshold;
                })
                .sorted((a, b) -> {
                    // Sort by total changes descending
                    var metricsA = commitMetricsCalculator.calculate(a, settings);
                    var metricsB = commitMetricsCalculator.calculate(b, settings);
                    int totalA = metricsA.linesAdded() + metricsA.linesDeleted();
                    int totalB = metricsB.linesAdded() + metricsB.linesDeleted();
                    return Integer.compare(totalB, totalA);
                })
                .limit(50)
                .map(c -> toCommitAffectedItem(c, settings))
                .toList();
    }

    /**
     * Creates a rich AffectedItemDto for commit-based bottlenecks.
     * Includes all commit template fields plus line change metrics.
     */
    private AffectedItemDto toCommitAffectedItem(Commit commit, DevelopmentAnalysisSettingsSnapshot settings) {
        var metrics = commitMetricsCalculator.calculate(commit, settings);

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
        // Commit template fields
        metadata.put("sha", sha);
        metadata.put("shortSha", shortSha);
        metadata.put("message", commit.getMessage());
        metadata.put("author", commit.getAuthor() != null ? commit.getAuthor().name() : null);
        metadata.put("date", commit.getAuthorDate() != null ? commit.getAuthorDate().toString() : null);
        metadata.put("organization", organization);
        metadata.put("repository", repository);

        // LARGE_COMMITS specific fields
        metadata.put("linesAdded", metrics.linesAdded());
        metadata.put("linesDeleted", metrics.linesDeleted());
        metadata.put("linesEdited", metrics.linesEdited());
        metadata.put("netLines", metrics.linesAdded() - metrics.linesDeleted());
        metadata.put("totalChanges", metrics.linesAdded() + metrics.linesDeleted() + metrics.linesEdited());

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
                .metadata(metadata)
                .build();
    }

    private List<AffectedItemDto> getAffectedCommitsPoorMsg(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            DevelopmentAnalysisSettingsSnapshot settings, Double minLength) {
        if (minLength == null) return List.of();
        return getCommitsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(c -> c.getMessage() != null)
                .filter(c -> c.getMessage().trim().length() < minLength)
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedCommitsAfterHours(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        return getCommitsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(c -> c.getAuthorDate() != null)
                .filter(c -> {
                    int hour = c.getAuthorDate().atZone(ZoneId.systemDefault()).getHour();
                    return hour < 9 || hour >= 18;
                })
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedCommitsWeekend(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        return getCommitsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(c -> c.getAuthorDate() != null)
                .filter(c -> {
                    DayOfWeek day = c.getAuthorDate().atZone(ZoneId.systemDefault()).getDayOfWeek();
                    return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
                })
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedCommitsHighChurn(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            DevelopmentAnalysisSettingsSnapshot settings, Double threshold) {
        if (threshold == null) threshold = 0.5; // Default 50% churn rate

        Double finalThreshold = threshold;
        return getCommitsForAnalysis(analysis, rangeStart, rangeEnd).stream()
                .filter(c -> {
                    var metrics = commitMetricsCalculator.calculate(c, settings);
                    int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                    if (totalLines == 0) return false;
                    double churnRate = (double) metrics.linesDeleted() / totalLines;
                    return churnRate >= finalThreshold;
                })
                .map(this::toAffectedItemDto)
                .limit(50)
                .toList();
    }

    private List<AffectedItemDto> getAffectedFilesHot(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd, Double threshold) {
        if (threshold == null) threshold = 5.0; // Default: files changed 5+ times

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        // Group commits by file path
        Map<String, List<Commit>> fileToCommits = new HashMap<>();
        for (Commit commit : commits) {
            if (commit.getFileChanges() != null) {
                for (var fileChange : commit.getFileChanges()) {
                    String path = fileChange.getFilePath();
                    fileToCommits.computeIfAbsent(path, k -> new ArrayList<>()).add(commit);
                }
            }
        }

        // Find hot files and convert to DTOs
        Double finalThreshold = threshold;
        return fileToCommits.entrySet().stream()
                .filter(e -> e.getValue().size() >= finalThreshold)
                .sorted((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()))
                .limit(50)
                .map(e -> {
                    List<Commit> fileCommits = e.getValue();
                    int changeCount = fileCommits.size();

                    // Find latest commit for this file
                    Commit latestCommit = fileCommits.stream()
                            .filter(c -> c.getAuthorDate() != null)
                            .max(Comparator.comparing(Commit::getAuthorDate))
                            .orElse(fileCommits.get(0));

                    Map<String, Object> metadata = new HashMap<>();
                    metadata.put("changeCount", changeCount);
                    metadata.put("filePath", e.getKey());

                    if (latestCommit.getAuthor() != null) {
                        metadata.put("author", latestCommit.getAuthor().name());
                    }
                    if (latestCommit.getAuthorDate() != null) {
                        metadata.put("date", latestCommit.getAuthorDate().toString());
                    }
                    if (latestCommit.getId() != null) {
                        metadata.put("sha", latestCommit.getId().value());
                    }

                    String fileName = e.getKey();
                    int lastSlash = fileName.lastIndexOf('/');
                    if (lastSlash >= 0) {
                        fileName = fileName.substring(lastSlash + 1);
                    }

                    return AffectedItemDto.builder()
                            .id(e.getKey())
                            .displayName(fileName + " (" + changeCount + " changes)")
                            .url(latestCommit.getWebUrl())
                            .subjectType("FILE")
                            .metadata(metadata)
                            .build();
                })
                .toList();
    }

    private AffectedItemDto toAffectedItemDto(PullRequest pr) {
        Map<String, Object> metadata = new HashMap<>();
        if (pr.getAuthor() != null) {
            metadata.put("author", pr.getAuthor().name());
        }
        if (pr.getCreatedAt() != null) {
            metadata.put("date", pr.getCreatedAt().toString());
        }
        metadata.put("state", pr.getState() != null ? pr.getState().name() : "UNKNOWN");

        return AffectedItemDto.builder()
                .id(String.valueOf(pr.getNumber()))
                .displayName(pr.getTitle())
                .url(pr.getWebUrl())
                .subjectType("PR")
                .metadata(metadata)
                .build();
    }

    private AffectedItemDto toAffectedItemDto(Commit commit) {
        Map<String, Object> metadata = new HashMap<>();
        if (commit.getAuthor() != null) {
            metadata.put("author", commit.getAuthor().name());
        }
        if (commit.getAuthorDate() != null) {
            metadata.put("date", commit.getAuthorDate().toString());
        }
        String sha = commit.getId() != null ? commit.getId().value() : null;
        if (sha != null) {
            metadata.put("sha", sha);
        }

        String displayName = commit.getMessage() != null
                ? (commit.getMessage().length() > 80
                        ? commit.getMessage().substring(0, 77) + "..."
                        : commit.getMessage())
                : (sha != null ? sha.substring(0, 7) : "unknown");

        return AffectedItemDto.builder()
                .id(sha)
                .displayName(displayName)
                .url(commit.getWebUrl())
                .subjectType("COMMIT")
                .metadata(metadata)
                .build();
    }

    // ==================== PR Bottleneck Evaluators ====================

    private RuleEvaluationResult evaluateSlowPickup(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            Double threshold, Double criticalThreshold) {

        List<PullRequest> prs = getPrsForAnalysis(analysis, rangeStart, rangeEnd);

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> {
                    Double pickupHours = pr.getComputedMetrics().timeToFirstReviewHours();
                    return pickupHours != null && pickupHours > threshold;
                })
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        double maxWait = affected.stream()
                .mapToDouble(pr -> pr.getComputedMetrics().timeToFirstReviewHours())
                .max().orElse(0);

        String rootCause = String.format("%d PRs waited >%.0f hours for first review (max: %.1f hours)",
                affected.size(), threshold, maxWait);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxWait)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxWaitHours", maxWait, "threshold", threshold))
                .build();
    }

    private RuleEvaluationResult evaluateLongReview(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            Double threshold, Double criticalThreshold) {

        List<PullRequest> prs = getPrsForAnalysis(analysis, rangeStart, rangeEnd);

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> {
                    Double totalHours = pr.getComputedMetrics().timeToMergeHours();
                    return totalHours != null && totalHours > threshold;
                })
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        double maxTime = affected.stream()
                .mapToDouble(pr -> pr.getComputedMetrics().timeToMergeHours())
                .max().orElse(0);

        String rootCause = String.format("%d PRs took >%.0f hours to merge (max: %.1f hours)",
                affected.size(), threshold, maxTime);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxTime)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxMergeHours", maxTime, "threshold", threshold))
                .build();
    }

    private RuleEvaluationResult evaluateOversizedPr(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            DevelopmentAnalysisSettingsSnapshot settings, Double threshold) {

        List<PullRequest> prs = getPrsForAnalysis(analysis, rangeStart, rangeEnd);

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> pr.getComputedMetrics().isOversized())
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        int maxLines = affected.stream()
                .mapToInt(pr -> pr.getComputedMetrics().totalLinesChanged())
                .max().orElse(0);

        long xlargeCount = affected.stream()
                .filter(pr -> pr.getComputedMetrics().sizeCategory() == PrSizeCategory.XLARGE)
                .count();

        String rootCause = String.format("%d PRs exceed %d lines (max: %d lines, %d XL)",
                affected.size(), threshold.intValue(), maxLines, xlargeCount);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxLines", maxLines, "xlargeCount", xlargeCount))
                .build();
    }

    private RuleEvaluationResult evaluatePingPong(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            Double warningThreshold, Double criticalThreshold) {

        List<PullRequest> prs = getPrsForAnalysis(analysis, rangeStart, rangeEnd);

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> pr.getComputedMetrics().reviewRounds() >= warningThreshold)
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        int maxRounds = affected.stream()
                .mapToInt(pr -> pr.getComputedMetrics().reviewRounds())
                .max().orElse(0);

        String rootCause = String.format("%d PRs have %.0f+ review rounds (max: %d rounds)",
                affected.size(), warningThreshold, maxRounds);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxRounds)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxRounds", maxRounds, "threshold", warningThreshold))
                .build();
    }

    private RuleEvaluationResult evaluateStalePr(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            Double warningDays, Double criticalDays) {

        List<PullRequest> prs = getPrsForAnalysis(analysis, rangeStart, rangeEnd);
        Instant now = Instant.now();

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.getMergedAt() == null && pr.getClosedAt() == null)
                .filter(pr -> {
                    Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();
                    long daysSinceActivity = ChronoUnit.DAYS.between(lastActivity, now);
                    return daysSinceActivity >= warningDays;
                })
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        long maxDays = affected.stream()
                .mapToLong(pr -> {
                    Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();
                    return ChronoUnit.DAYS.between(lastActivity, now);
                })
                .max().orElse(0);

        String rootCause = String.format("%d PRs with no activity for %.0f+ days (oldest: %d days)",
                affected.size(), warningDays, maxDays);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxDays)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxDaysInactive", maxDays, "threshold", warningDays))
                .build();
    }

    // ==================== PR Quality Evaluators ====================

    private RuleEvaluationResult evaluateTooManyFiles(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            Double warningThreshold, Double criticalThreshold) {

        List<PullRequest> prs = getPrsForAnalysis(analysis, rangeStart, rangeEnd);

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> pr.getComputedMetrics().filesChanged() >= warningThreshold)
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        int maxFiles = affected.stream()
                .mapToInt(pr -> pr.getComputedMetrics().filesChanged())
                .max().orElse(0);

        String rootCause = String.format("%d PRs have %.0f+ files changed (max: %d files)",
                affected.size(), warningThreshold, maxFiles);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxFiles)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxFiles", maxFiles, "threshold", warningThreshold))
                .build();
    }

    private RuleEvaluationResult evaluateSelfMerge(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {

        List<PullRequest> prs = getPrsForAnalysis(analysis, rangeStart, rangeEnd);

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.getMergedAt() != null)
                .filter(pr -> pr.getMergedBy() != null && pr.getAuthor() != null)
                .filter(pr -> pr.getMergedBy().equals(pr.getAuthor().name()) ||
                        pr.getMergedBy().equals(pr.getAuthor().email()))
                .filter(pr -> CollectionUtils.isEmpty(pr.getReviews()))
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        String rootCause = String.format("%d PRs merged by author without review", affected.size());

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .build();
    }

    private RuleEvaluationResult evaluateNoReviewer(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {

        List<PullRequest> prs = getPrsForAnalysis(analysis, rangeStart, rangeEnd);

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.getMergedAt() != null)
                .filter(pr -> CollectionUtils.isEmpty(pr.getReviews()))
                .filter(pr -> pr.reviewerCount() == 0)
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        String rootCause = String.format("%d PRs merged without any reviewer", affected.size());

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .build();
    }

    private RuleEvaluationResult evaluateSingleReviewer(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {

        List<PullRequest> prs = getPrsForAnalysis(analysis, rangeStart, rangeEnd);

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.getMergedAt() != null)
                .filter(pr -> CollectionUtils.isNotEmpty(pr.getReviews()))
                .filter(pr -> pr.reviewerCount() == 1)
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        String rootCause = String.format("%d PRs had only one reviewer", affected.size());

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .build();
    }

    // ==================== Commit Evaluators ====================

    private RuleEvaluationResult evaluateLargeCommits(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            DevelopmentAnalysisSettingsSnapshot settings, Double warningLines, Double criticalLines) {

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        List<Commit> affected = commits.stream()
                .filter(c -> {
                    var metrics = commitMetricsCalculator.calculate(c, settings);
                    int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                    return totalLines >= warningLines;
                })
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        int maxLines = affected.stream()
                .mapToInt(c -> {
                    var metrics = commitMetricsCalculator.calculate(c, settings);
                    return metrics.linesAdded() + metrics.linesDeleted();
                })
                .max().orElse(0);

        String rootCause = String.format("%d commits with %.0f+ lines (max: %d lines)",
                affected.size(), warningLines, maxLines);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxLines)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("COMMIT")
                .payload(Map.of("maxLines", maxLines, "threshold", warningLines))
                .build();
    }

    private RuleEvaluationResult evaluateHighChurn(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            DevelopmentAnalysisSettingsSnapshot settings, Double warningPercent, Double criticalPercent) {

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        if (commits.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        // Calculate churn rate for each commit (deleted lines / total lines)
        double threshold = warningPercent != null ? warningPercent / 100.0 : 0.5; // Default 50%

        List<Commit> affected = commits.stream()
                .filter(c -> {
                    var metrics = commitMetricsCalculator.calculate(c, settings);
                    int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                    if (totalLines == 0) return false;
                    double churnRate = (double) metrics.linesDeleted() / totalLines;
                    return churnRate >= threshold;
                })
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        double maxChurn = affected.stream()
                .mapToDouble(c -> {
                    var metrics = commitMetricsCalculator.calculate(c, settings);
                    int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                    return totalLines > 0 ? (double) metrics.linesDeleted() / totalLines : 0;
                })
                .max().orElse(0);

        String rootCause = String.format("%d commits with >%.0f%% code churn (max: %.1f%%)",
                affected.size(), threshold * 100, maxChurn * 100);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxChurn * 100)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("COMMIT")
                .payload(Map.of("maxChurnPercent", maxChurn * 100, "threshold", threshold * 100))
                .build();
    }

    private RuleEvaluationResult evaluateHotFiles(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            Double threshold) {

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        Map<String, Integer> fileChangeCounts = new HashMap<>();
        for (Commit commit : commits) {
            if (commit.getFileChanges() != null) {
                for (var fileChange : commit.getFileChanges()) {
                    String path = fileChange.getFilePath();
                    fileChangeCounts.merge(path, 1, Integer::sum);
                }
            }
        }

        List<String> hotFiles = fileChangeCounts.entrySet().stream()
                .filter(e -> e.getValue() >= threshold)
                .map(Map.Entry::getKey)
                .toList();

        if (hotFiles.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        int maxChanges = fileChangeCounts.values().stream()
                .filter(v -> v >= threshold)
                .max(Integer::compareTo)
                .orElse(0);

        String rootCause = String.format("%d files changed %.0f+ times (max: %d changes)",
                hotFiles.size(), threshold, maxChanges);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(hotFiles.size())
                .rootCauseMessage(rootCause)
                .affectedCount(hotFiles.size())
                .subjectType("FILE")
                .payload(Map.of("maxChanges", maxChanges, "threshold", threshold))
                .build();
    }

    private RuleEvaluationResult evaluatePoorCommitMessages(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            DevelopmentAnalysisSettingsSnapshot settings, Double minLength, Double criticalLength) {

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        List<Commit> affected = commits.stream()
                .filter(c -> c.getMessage() != null)
                .filter(c -> c.getMessage().trim().length() < minLength)
                .toList();

        if (affected.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        int shortestLength = affected.stream()
                .mapToInt(c -> c.getMessage().trim().length())
                .min().orElse(0);

        String rootCause = String.format("%d commits with messages <%.0f characters (shortest: %d chars)",
                affected.size(), minLength, shortestLength);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("COMMIT")
                .payload(Map.of("shortestMessage", shortestLength, "threshold", minLength))
                .build();
    }

    // ==================== Developer Wellbeing Evaluators ====================

    private RuleEvaluationResult evaluateAfterHours(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            Double warningPercent, Double criticalPercent) {

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        if (commits.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        long afterHoursCount = commits.stream()
                .filter(c -> c.getAuthorDate() != null)
                .filter(c -> {
                    int hour = c.getAuthorDate().atZone(ZoneId.systemDefault()).getHour();
                    return hour < 9 || hour >= 18;
                })
                .count();

        double afterHoursPercent = (afterHoursCount * 100.0) / commits.size();

        if (afterHoursPercent < warningPercent) {
            return RuleEvaluationResult.noBottleneck();
        }

        String rootCause = String.format("%.1f%% of commits made outside work hours (9am-6pm)",
                afterHoursPercent);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(afterHoursPercent)
                .rootCauseMessage(rootCause)
                .affectedCount((int) afterHoursCount)
                .subjectType("COMMIT")
                .payload(Map.of("afterHoursPercent", afterHoursPercent, "threshold", warningPercent))
                .build();
    }

    private RuleEvaluationResult evaluateWeekendWork(
            DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd,
            Double warningPercent, Double criticalPercent) {

        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        if (commits.isEmpty()) {
            return RuleEvaluationResult.noBottleneck();
        }

        long weekendCount = commits.stream()
                .filter(c -> c.getAuthorDate() != null)
                .filter(c -> {
                    DayOfWeek day = c.getAuthorDate().atZone(ZoneId.systemDefault()).getDayOfWeek();
                    return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
                })
                .count();

        double weekendPercent = (weekendCount * 100.0) / commits.size();

        if (weekendPercent < warningPercent) {
            return RuleEvaluationResult.noBottleneck();
        }

        String rootCause = String.format("%.1f%% of commits made on weekends", weekendPercent);

        return RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(weekendPercent)
                .rootCauseMessage(rootCause)
                .affectedCount((int) weekendCount)
                .subjectType("COMMIT")
                .payload(Map.of("weekendPercent", weekendPercent, "threshold", warningPercent))
                .build();
    }

    // ==================== Helper Methods ====================

    private List<PullRequest> getPrsForAnalysis(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        PullRequestFilterCriteria.PullRequestFilterCriteriaBuilder builder = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .createdAtFrom(rangeStart)
                .createdAtTo(rangeEnd);

        String selectionMode = analysis.getSelectionMode();
        if ("SINGLE_REPO".equals(selectionMode) ||
                (selectionMode == null && analysis.getRepositoryFullName() != null
                        && !"*".equals(analysis.getRepositoryFullName()))) {
            builder.targetRepoFullName(analysis.getRepositoryFullName());
        } else if ("FILTER_BY_ORG".equals(selectionMode) && analysis.getOrganization() != null) {
            builder.targetRepoFullNamePrefix(analysis.getOrganization() + "/");
        }

        return pullRequestRepository.find(builder.build(), Pageable.unpaged()).getContent();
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
