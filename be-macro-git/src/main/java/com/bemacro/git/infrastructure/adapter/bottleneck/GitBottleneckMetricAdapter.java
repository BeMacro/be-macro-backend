package com.bemacro.git.infrastructure.adapter.bottleneck;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.RuleEvaluationResult;
import com.bemacro.bottleneck.application.port.input.BottleneckMetricPort;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.bottleneck.domain.entity.AtomicRule;
import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Git module's implementation of BottleneckMetricPort.
 *
 * Each rule is handled by a single evaluator which computes BOTH the
 * {@link RuleEvaluationResult} and the affected item list in one pass,
 * eliminating the previous duplication between evaluate-rule and
 * get-affected-items logic. Evaluators are dispatched via a code-to-evaluator
 * map instead of string switches.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GitBottleneckMetricAdapter implements BottleneckMetricPort {

    private static final String CONTEXT_TYPE = "DEVELOPMENT";

    private static final int AFFECTED_ITEM_LIMIT = 50;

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

    private final DevelopmentAnalysisRepository analysisRepository;
    private final PullRequestRepository pullRequestRepository;
    private final CommitRepository commitRepository;
    private final DevelopmentAnalysisSettingsService settingsService;
    private final RuleEvaluationService ruleEvaluationService;
    private final CommitMetricsCalculator commitMetricsCalculator;

    /**
     * Dispatch table: each rule code maps to a single evaluator that produces
     * both the evaluation result and the affected item list. Replaces the two
     * parallel string switches that existed previously.
     */
    private final Map<String, BottleneckRuleEvaluator> evaluators = Map.ofEntries(
            Map.entry("SLOW_PICKUP", this::evaluateSlowPickup),
            Map.entry("LONG_REVIEW", this::evaluateLongReview),
            Map.entry("OVERSIZED_PR", this::evaluateOversizedPr),
            Map.entry("PING_PONG", this::evaluatePingPong),
            Map.entry("STALE_PR", this::evaluateStalePr),
            Map.entry("TOO_MANY_FILES", this::evaluateTooManyFiles),
            Map.entry("SELF_MERGE", this::evaluateSelfMerge),
            Map.entry("NO_REVIEWER", this::evaluateNoReviewer),
            Map.entry("SINGLE_REVIEWER", this::evaluateSingleReviewer),
            Map.entry("LARGE_COMMITS", this::evaluateLargeCommits),
            Map.entry("HIGH_CHURN", this::evaluateHighChurn),
            Map.entry("HOT_FILES", this::evaluateHotFiles),
            Map.entry("POOR_COMMIT_MSG", this::evaluatePoorCommitMsg),
            Map.entry("AFTER_HOURS", this::evaluateAfterHours),
            Map.entry("WEEKEND_WORK", this::evaluateWeekendWork)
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

        BottleneckRuleEvaluator evaluator = evaluators.get(ruleCode);
        if (Objects.isNull(evaluator)) {
            log.debug("Rule {} evaluation not yet implemented in adapter", ruleCode);
            return RuleEvaluationResult.noBottleneck();
        }

        EvaluationContext ctx = prepareContext(contextId, ruleCode, rangeStart, rangeEnd, true);
        if (Objects.isNull(ctx)) {
            return RuleEvaluationResult.noBottleneck();
        }
        return evaluator.evaluate(ctx).result();
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID contextId, String ruleCode, Instant rangeStart, Instant rangeEnd) {
        BottleneckRuleEvaluator evaluator = evaluators.get(ruleCode);
        if (Objects.isNull(evaluator)) {
            return List.of();
        }
        EvaluationContext ctx = prepareContext(contextId, ruleCode, rangeStart, rangeEnd, false);
        if (Objects.isNull(ctx)) {
            return List.of();
        }
        return evaluator.evaluate(ctx).affectedItems();
    }

    // ==================== Context Preparation ====================

    /**
     * Builds an {@link EvaluationContext} containing the analysis, effective
     * settings, thresholds and lazily-fetched PR/commit data. Returns null
     * when the analysis or rule selection cannot be resolved.
     *
     * @param requireAnalysisExists when true, a missing analysis throws
     *                              {@link ResourceNotFoundException} (evaluateRule path);
     *                              when false, missing analysis returns null (getAffectedItems path)
     */
    private EvaluationContext prepareContext(UUID contextId, String ruleCode, Instant rangeStart, Instant rangeEnd,
            boolean requireAnalysisExists) {
        DevelopmentAnalysis analysis = analysisRepository.findById(contextId).orElse(null);
        if (Objects.isNull(analysis)) {
            if (requireAnalysisExists) {
                throw new ResourceNotFoundException("DevelopmentAnalysis", contextId);
            }
            return null;
        }

        DevelopmentAnalysisSettingsSnapshot settings = settingsService.getSettings(contextId);

        AtomicRuleWithSelection ruleWithSelection =
                ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", contextId).stream()
                        .filter(r -> r.getRule().getCode().equals(ruleCode))
                        .findFirst()
                        .orElse(null);
        if (Objects.isNull(ruleWithSelection)) {
            return null;
        }

        Double threshold = ruleWithSelection.getEffectiveThreshold();
        Double warningThreshold = ruleWithSelection.getEffectiveWarningThreshold();
        Double criticalThreshold = ruleWithSelection.getEffectiveCriticalThreshold();

        Supplier<List<PullRequest>> prsSupplier =
                memoize(() -> getPrsForAnalysis(analysis, rangeStart, rangeEnd));
        Supplier<List<Commit>> commitsSupplier =
                memoize(() -> getCommitsForAnalysis(analysis, rangeStart, rangeEnd));

        return new EvaluationContext(settings, threshold, warningThreshold, criticalThreshold, prsSupplier, commitsSupplier);
    }

    // ==================== PR Bottleneck Evaluators ====================

    private RuleEvaluation evaluateSlowPickup(EvaluationContext ctx) {
        if (Objects.isNull(ctx.threshold())) {
            return RuleEvaluation.none();
        }
        double threshold = ctx.threshold();
        List<PullRequest> affected = ctx.prs().stream()
                .filter(PullRequest::hasComputedMetrics)
                .filter(pr -> {
                    Double pickupHours = pr.getComputedMetrics().timeToFirstReviewHours();
                    return Objects.nonNull(pickupHours) && pickupHours > threshold;
                })
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        double maxWait = affected.stream()
                .mapToDouble(pr -> pr.getComputedMetrics().timeToFirstReviewHours())
                .max().orElse(0);
        String rootCause = String.format("%d PRs waited >%.0f hours for first review (max: %.1f hours)",
                affected.size(), threshold, maxWait);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxWait)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxWaitHours", maxWait, "threshold", threshold))
                .build();
        return new RuleEvaluation(result, toPrAffectedItems(affected));
    }

    private RuleEvaluation evaluateLongReview(EvaluationContext ctx) {
        if (Objects.isNull(ctx.threshold())) {
            return RuleEvaluation.none();
        }
        double threshold = ctx.threshold();
        List<PullRequest> affected = ctx.prs().stream()
                .filter(PullRequest::hasComputedMetrics)
                .filter(pr -> {
                    Double totalHours = pr.getComputedMetrics().timeToMergeHours();
                    return Objects.nonNull(totalHours) && totalHours > threshold;
                })
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        double maxTime = affected.stream()
                .mapToDouble(pr -> pr.getComputedMetrics().timeToMergeHours())
                .max().orElse(0);
        String rootCause = String.format("%d PRs took >%.0f hours to merge (max: %.1f hours)",
                affected.size(), threshold, maxTime);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxTime)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxMergeHours", maxTime, "threshold", threshold))
                .build();
        return new RuleEvaluation(result, toPrAffectedItems(affected));
    }

    private RuleEvaluation evaluateOversizedPr(EvaluationContext ctx) {
        List<PullRequest> affected = ctx.prs().stream()
                .filter(PullRequest::hasComputedMetrics)
                .filter(pr -> pr.getComputedMetrics().isOversized())
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        int maxLines = affected.stream()
                .mapToInt(pr -> pr.getComputedMetrics().totalLinesChanged())
                .max().orElse(0);
        long xlargeCount = affected.stream()
                .filter(pr -> pr.getComputedMetrics().sizeCategory() == PrSizeCategory.XLARGE)
                .count();
        int thresholdLines = Objects.nonNull(ctx.threshold()) ? ctx.threshold().intValue() : 0;
        String rootCause = String.format("%d PRs exceed %d lines (max: %d lines, %d XL)",
                affected.size(), thresholdLines, maxLines, xlargeCount);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxLines", maxLines, "xlargeCount", xlargeCount))
                .build();
        return new RuleEvaluation(result, toPrAffectedItems(affected));
    }

    private RuleEvaluation evaluatePingPong(EvaluationContext ctx) {
        if (Objects.isNull(ctx.warningThreshold())) {
            return RuleEvaluation.none();
        }
        double threshold = ctx.warningThreshold();
        List<PullRequest> affected = ctx.prs().stream()
                .filter(PullRequest::hasComputedMetrics)
                .filter(pr -> pr.getComputedMetrics().reviewRounds() >= threshold)
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        int maxRounds = affected.stream()
                .mapToInt(pr -> pr.getComputedMetrics().reviewRounds())
                .max().orElse(0);
        String rootCause = String.format("%d PRs have %.0f+ review rounds (max: %d rounds)",
                affected.size(), threshold, maxRounds);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxRounds)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxRounds", maxRounds, "threshold", threshold))
                .build();
        return new RuleEvaluation(result, toPrAffectedItems(affected));
    }

    private RuleEvaluation evaluateStalePr(EvaluationContext ctx) {
        if (Objects.isNull(ctx.warningThreshold())) {
            return RuleEvaluation.none();
        }
        double warningDays = ctx.warningThreshold();
        Instant now = Instant.now();
        List<PullRequest> affected = ctx.prs().stream()
                .filter(pr -> Objects.isNull(pr.getMergedAt()) && Objects.isNull(pr.getClosedAt()))
                .filter(pr -> {
                    Instant lastActivity = Objects.nonNull(pr.getUpdatedAt()) ? pr.getUpdatedAt() : pr.getCreatedAt();
                    long daysSinceActivity = ChronoUnit.DAYS.between(lastActivity, now);
                    return daysSinceActivity >= warningDays;
                })
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        long maxDays = affected.stream()
                .mapToLong(pr -> {
                    Instant lastActivity = Objects.nonNull(pr.getUpdatedAt()) ? pr.getUpdatedAt() : pr.getCreatedAt();
                    return ChronoUnit.DAYS.between(lastActivity, now);
                })
                .max().orElse(0);
        String rootCause = String.format("%d PRs with no activity for %.0f+ days (oldest: %d days)",
                affected.size(), warningDays, maxDays);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxDays)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxDaysInactive", maxDays, "threshold", warningDays))
                .build();
        return new RuleEvaluation(result, toPrAffectedItems(affected));
    }

    // ==================== PR Quality Evaluators ====================

    private RuleEvaluation evaluateTooManyFiles(EvaluationContext ctx) {
        if (Objects.isNull(ctx.warningThreshold())) {
            return RuleEvaluation.none();
        }
        double threshold = ctx.warningThreshold();
        List<PullRequest> affected = ctx.prs().stream()
                .filter(PullRequest::hasComputedMetrics)
                .filter(pr -> pr.getComputedMetrics().filesChanged() >= threshold)
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        int maxFiles = affected.stream()
                .mapToInt(pr -> pr.getComputedMetrics().filesChanged())
                .max().orElse(0);
        String rootCause = String.format("%d PRs have %.0f+ files changed (max: %d files)",
                affected.size(), threshold, maxFiles);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxFiles)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .payload(Map.of("maxFiles", maxFiles, "threshold", threshold))
                .build();
        return new RuleEvaluation(result, toPrAffectedItems(affected));
    }

    private RuleEvaluation evaluateSelfMerge(EvaluationContext ctx) {
        List<PullRequest> affected = ctx.prs().stream()
                .filter(pr -> Objects.nonNull(pr.getMergedAt()))
                .filter(pr -> Objects.nonNull(pr.getMergedBy()) && Objects.nonNull(pr.getAuthor()))
                .filter(pr -> pr.getMergedBy().equals(pr.getAuthor().name()) ||
                        pr.getMergedBy().equals(pr.getAuthor().email()))
                .filter(pr -> CollectionUtils.isEmpty(pr.getReviews()))
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        String rootCause = String.format("%d PRs merged by author without review", affected.size());
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .build();
        return new RuleEvaluation(result, toPrAffectedItems(affected));
    }

    private RuleEvaluation evaluateNoReviewer(EvaluationContext ctx) {
        List<PullRequest> affected = ctx.prs().stream()
                .filter(pr -> Objects.nonNull(pr.getMergedAt()))
                .filter(pr -> CollectionUtils.isEmpty(pr.getReviews()))
                .filter(pr -> pr.reviewerCount() == 0)
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        String rootCause = String.format("%d PRs merged without any reviewer", affected.size());
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .build();
        return new RuleEvaluation(result, toPrAffectedItems(affected));
    }

    private RuleEvaluation evaluateSingleReviewer(EvaluationContext ctx) {
        List<PullRequest> affected = ctx.prs().stream()
                .filter(pr -> Objects.nonNull(pr.getMergedAt()))
                .filter(pr -> CollectionUtils.isNotEmpty(pr.getReviews()))
                .filter(pr -> pr.reviewerCount() == 1)
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        String rootCause = String.format("%d PRs had only one reviewer", affected.size());
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("PR")
                .build();
        return new RuleEvaluation(result, toPrAffectedItems(affected));
    }

    // ==================== Commit Evaluators ====================

    private RuleEvaluation evaluateLargeCommits(EvaluationContext ctx) {
        if (Objects.isNull(ctx.warningThreshold())) {
            return RuleEvaluation.none();
        }
        double warningLines = ctx.warningThreshold();

        Map<Commit, Integer> totalByCommit = new LinkedHashMap<>();
        for (Commit commit : ctx.commits()) {
            var metrics = commitMetricsCalculator.calculate(commit, ctx.settings());
            totalByCommit.put(commit, metrics.linesAdded() + metrics.linesDeleted());
        }
        List<Commit> affected = ctx.commits().stream()
                .filter(c -> totalByCommit.get(c) >= warningLines)
                .sorted((a, b) -> Integer.compare(totalByCommit.get(b), totalByCommit.get(a)))
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        int maxLines = affected.stream()
                .mapToInt(totalByCommit::get)
                .max().orElse(0);
        String rootCause = String.format("%d commits with %.0f+ lines (max: %d lines)",
                affected.size(), warningLines, maxLines);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxLines)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("COMMIT")
                .payload(Map.of("maxLines", maxLines, "threshold", warningLines))
                .build();
        List<AffectedItemDto> items = affected.stream()
                .limit(AFFECTED_ITEM_LIMIT)
                .map(c -> toCommitAffectedItem(c, ctx.settings()))
                .toList();
        return new RuleEvaluation(result, items);
    }

    private RuleEvaluation evaluateHighChurn(EvaluationContext ctx) {
        // Threshold stored as a percentage (e.g. 30 means 30%) -> normalized to a 0..1 fraction.
        double threshold = Objects.nonNull(ctx.warningThreshold()) ? ctx.warningThreshold() / 100.0 : 0.5;

        Map<Commit, Double> churnByCommit = new LinkedHashMap<>();
        for (Commit commit : ctx.commits()) {
            var metrics = commitMetricsCalculator.calculate(commit, ctx.settings());
            int totalLines = metrics.linesAdded() + metrics.linesDeleted();
            churnByCommit.put(commit, totalLines > 0 ? (double) metrics.linesDeleted() / totalLines : 0.0);
        }
        List<Commit> affected = ctx.commits().stream()
                .filter(c -> churnByCommit.get(c) >= threshold)
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        double maxChurn = affected.stream()
                .mapToDouble(churnByCommit::get)
                .max().orElse(0);
        String rootCause = String.format("%d commits with >%.0f%% code churn (max: %.1f%%)",
                affected.size(), threshold * 100, maxChurn * 100);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(maxChurn * 100)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("COMMIT")
                .payload(Map.of("maxChurnPercent", maxChurn * 100, "threshold", threshold * 100))
                .build();
        return new RuleEvaluation(result, toCommitAffectedItems(affected));
    }

    private RuleEvaluation evaluateHotFiles(EvaluationContext ctx) {
        double threshold = Objects.nonNull(ctx.warningThreshold()) ? ctx.warningThreshold() : 5.0;

        Map<String, List<Commit>> fileToCommits = new HashMap<>();
        for (Commit commit : ctx.commits()) {
            if (Objects.nonNull(commit.getFileChanges())) {
                for (var fileChange : commit.getFileChanges()) {
                    fileToCommits.computeIfAbsent(fileChange.getFilePath(), k -> new ArrayList<>()).add(commit);
                }
            }
        }
        List<Map.Entry<String, List<Commit>>> hotEntries = fileToCommits.entrySet().stream()
                .filter(e -> e.getValue().size() >= threshold)
                .sorted((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()))
                .toList();
        if (hotEntries.isEmpty()) {
            return RuleEvaluation.none();
        }
        int maxChanges = hotEntries.stream()
                .mapToInt(e -> e.getValue().size())
                .max().orElse(0);
        String rootCause = String.format("%d files changed %.0f+ times (max: %d changes)",
                hotEntries.size(), threshold, maxChanges);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(hotEntries.size())
                .rootCauseMessage(rootCause)
                .affectedCount(hotEntries.size())
                .subjectType("FILE")
                .payload(Map.of("maxChanges", maxChanges, "threshold", threshold))
                .build();
        List<AffectedItemDto> items = hotEntries.stream()
                .limit(AFFECTED_ITEM_LIMIT)
                .map(e -> toFileAffectedItem(e.getKey(), e.getValue()))
                .toList();
        return new RuleEvaluation(result, items);
    }

    private RuleEvaluation evaluatePoorCommitMsg(EvaluationContext ctx) {
        if (Objects.isNull(ctx.warningThreshold())) {
            return RuleEvaluation.none();
        }
        double minLength = ctx.warningThreshold();
        List<Commit> affected = ctx.commits().stream()
                .filter(c -> Objects.nonNull(c.getMessage()))
                .filter(c -> c.getMessage().trim().length() < minLength)
                .toList();
        if (affected.isEmpty()) {
            return RuleEvaluation.none();
        }
        int shortestLength = affected.stream()
                .mapToInt(c -> c.getMessage().trim().length())
                .min().orElse(0);
        String rootCause = String.format("%d commits with messages <%.0f characters (shortest: %d chars)",
                affected.size(), minLength, shortestLength);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(affected.size())
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("COMMIT")
                .payload(Map.of("shortestMessage", shortestLength, "threshold", minLength))
                .build();
        return new RuleEvaluation(result, toCommitAffectedItems(affected));
    }

    // ==================== Developer Wellbeing Evaluators ====================

    private RuleEvaluation evaluateAfterHours(EvaluationContext ctx) {
        List<Commit> commits = ctx.commits();
        if (commits.isEmpty()) {
            return RuleEvaluation.none();
        }
        List<Commit> affected = commits.stream()
                .filter(c -> c.getAuthorDate() != null)
                .filter(c -> {
                    int hour = c.getAuthorDate().atZone(ZoneId.systemDefault()).getHour();
                    return hour < 9 || hour >= 18;
                })
                .toList();
        List<AffectedItemDto> items = toCommitAffectedItems(affected);
        double afterHoursPercent = (affected.size() * 100.0) / commits.size();
        if (Objects.isNull(ctx.warningThreshold()) || afterHoursPercent < ctx.warningThreshold()) {
            return new RuleEvaluation(RuleEvaluationResult.noBottleneck(), items);
        }
        String rootCause = String.format("%.1f%% of commits made outside work hours (9am-6pm)", afterHoursPercent);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(afterHoursPercent)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("COMMIT")
                .payload(Map.of("afterHoursPercent", afterHoursPercent, "threshold", ctx.warningThreshold()))
                .build();
        return new RuleEvaluation(result, items);
    }

    private RuleEvaluation evaluateWeekendWork(EvaluationContext ctx) {
        List<Commit> commits = ctx.commits();
        if (commits.isEmpty()) {
            return RuleEvaluation.none();
        }
        List<Commit> affected = commits.stream()
                .filter(c -> Objects.nonNull(c.getAuthorDate()))
                .filter(c -> {
                    DayOfWeek day = c.getAuthorDate().atZone(ZoneId.systemDefault()).getDayOfWeek();
                    return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
                })
                .toList();
        List<AffectedItemDto> items = toCommitAffectedItems(affected);
        double weekendPercent = (affected.size() * 100.0) / commits.size();
        if (Objects.isNull(ctx.warningThreshold()) || weekendPercent < ctx.warningThreshold()) {
            return new RuleEvaluation(RuleEvaluationResult.noBottleneck(), items);
        }
        String rootCause = String.format("%.1f%% of commits made on weekends", weekendPercent);
        RuleEvaluationResult result = RuleEvaluationResult.builder()
                .bottleneckDetected(true)
                .metricValue(weekendPercent)
                .rootCauseMessage(rootCause)
                .affectedCount(affected.size())
                .subjectType("COMMIT")
                .payload(Map.of("weekendPercent", weekendPercent, "threshold", ctx.warningThreshold()))
                .build();
        return new RuleEvaluation(result, items);
    }

    // ==================== Affected Item Mapping ====================

    private List<AffectedItemDto> toPrAffectedItems(List<PullRequest> prs) {
        return prs.stream()
                .limit(AFFECTED_ITEM_LIMIT)
                .map(this::toAffectedItemDto)
                .toList();
    }

    private List<AffectedItemDto> toCommitAffectedItems(List<Commit> commits) {
        return commits.stream()
                .limit(AFFECTED_ITEM_LIMIT)
                .map(this::toAffectedItemDto)
                .toList();
    }

    private AffectedItemDto toAffectedItemDto(PullRequest pr) {
        Map<String, Object> metadata = new HashMap<>();
        if (Objects.nonNull(pr.getAuthor())) {
            metadata.put("author", pr.getAuthor().name());
        }
        if (Objects.nonNull(pr.getCreatedAt())) {
            metadata.put("date", pr.getCreatedAt().toString());
        }
        metadata.put("state", Objects.nonNull(pr.getState()) ? pr.getState().name() : "UNKNOWN");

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
        if (Objects.nonNull(commit.getAuthor())) {
            metadata.put("author", commit.getAuthor().name());
        }
        if (Objects.nonNull(commit.getAuthorDate())) {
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

    /**
     * Creates a rich AffectedItemDto for commit-based bottlenecks.
     * Includes all commit template fields plus line change metrics.
     */
    private AffectedItemDto toCommitAffectedItem(Commit commit, DevelopmentAnalysisSettingsSnapshot settings) {
        var metrics = commitMetricsCalculator.calculate(commit, settings);

        String sha = commit.getId() != null ? commit.getId().value() : null;
        String shortSha = commit.shortSha();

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

    private AffectedItemDto toFileAffectedItem(String filePath, List<Commit> fileCommits) {
        int changeCount = fileCommits.size();
        Commit latestCommit = fileCommits.stream()
                .filter(c -> c.getAuthorDate() != null)
                .max(java.util.Comparator.comparing(Commit::getAuthorDate))
                .orElse(fileCommits.getFirst());

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("changeCount", changeCount);
        metadata.put("filePath", filePath);
        if (latestCommit.getAuthor() != null) {
            metadata.put("author", latestCommit.getAuthor().name());
        }
        if (latestCommit.getAuthorDate() != null) {
            metadata.put("date", latestCommit.getAuthorDate().toString());
        }
        if (latestCommit.getId() != null) {
            metadata.put("sha", latestCommit.getId().value());
        }

        String fileName = filePath;
        int lastSlash = fileName.lastIndexOf('/');
        if (lastSlash >= 0) {
            fileName = fileName.substring(lastSlash + 1);
        }

        return AffectedItemDto.builder()
                .id(filePath)
                .displayName(fileName + " (" + changeCount + " changes)")
                .url(latestCommit.getWebUrl())
                .subjectType("FILE")
                .metadata(metadata)
                .build();
    }

    // ==================== Data Fetching ====================

    private List<PullRequest> getPrsForAnalysis(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .createdAtFrom(rangeStart)
                .createdAtTo(rangeEnd)
                .targetRepoFullName(analysis.getRepositoryFullName())
                .build();
        return pullRequestRepository.findAll(criteria);
    }

    private List<Commit> getCommitsForAnalysis(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        CommitFilterCriteria criteria = CommitFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .authorDateFrom(rangeStart)
                .authorDateTo(rangeEnd)
                .repositoryFullName(analysis.getRepositoryFullName())
                .build();
        return commitRepository.findAll(criteria);
    }

    /**
     * Returns a memoizing supplier: the delegate is invoked at most once and the
     * result cached. Evaluation within a single rule call is single-threaded.
     */
    private static <T> Supplier<T> memoize(Supplier<T> delegate) {
        return new Supplier<>() {
            private boolean loaded;
            private T value;

            @Override
            public T get() {
                if (!loaded) {
                    value = delegate.get();
                    loaded = true;
                }
                return value;
            }
        };
    }

    // ==================== Internal Types ====================

    @FunctionalInterface
    private interface BottleneckRuleEvaluator {
        RuleEvaluation evaluate(EvaluationContext ctx);
    }

    /**
     * Holds everything a rule evaluator needs: effective thresholds, settings,
     * and lazily-fetched PR/commit data (each fetched at most once per call).
     */
    private static final class EvaluationContext {
        private final DevelopmentAnalysisSettingsSnapshot settings;
        private final Double threshold;
        private final Double warningThreshold;
        private final Double criticalThreshold;
        private final Supplier<List<PullRequest>> prsSupplier;
        private final Supplier<List<Commit>> commitsSupplier;

        EvaluationContext(DevelopmentAnalysisSettingsSnapshot settings, Double threshold, Double warningThreshold,
                Double criticalThreshold, Supplier<List<PullRequest>> prsSupplier, Supplier<List<Commit>> commitsSupplier) {
            this.settings = settings;
            this.threshold = threshold;
            this.warningThreshold = warningThreshold;
            this.criticalThreshold = criticalThreshold;
            this.prsSupplier = prsSupplier;
            this.commitsSupplier = commitsSupplier;
        }

        DevelopmentAnalysisSettingsSnapshot settings() {
            return settings;
        }

        Double threshold() {
            return threshold;
        }

        Double warningThreshold() {
            return warningThreshold;
        }

        Double criticalThreshold() {
            return criticalThreshold;
        }

        List<PullRequest> prs() {
            return prsSupplier.get();
        }

        List<Commit> commits() {
            return commitsSupplier.get();
        }
    }

    /**
     * Combined output of a rule evaluator: the evaluation result plus the
     * affected item list. Both are computed in a single pass so that
     * {@link #evaluateRule} and {@link #getAffectedItems} share one code path.
     */
    private record RuleEvaluation(RuleEvaluationResult result, List<AffectedItemDto> affectedItems) {
        static RuleEvaluation none() {
            return new RuleEvaluation(RuleEvaluationResult.noBottleneck(), List.of());
        }
    }
}