package com.bemacro.git.application.service.bottleneck;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.application.service.bottleneck.dto.*;
import com.bemacro.git.application.service.i18n.BottleneckMessageResolver;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.CommitMetricsCalculator.GitWorkTypeMetrics;
import com.bemacro.git.domain.entity.BottleneckDetectionResult;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for detecting bottlenecks in development analysis.
 * Analyzes PRs and commits against configured thresholds.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BottleneckDetectionService {

        private final DevelopmentAnalysisRepository developmentAnalysisRepository;
        private final PullRequestRepository pullRequestRepository;
        private final CommitRepository commitRepository;
        private final EffectiveSettingsService effectiveSettingsService;
        private final RuleEvaluationService ruleEvaluationService;
        private final BottleneckMessageResolver messageResolver;
        private final CommitMetricsCalculator commitMetricsCalculator;
        private final ObjectMapper objectMapper;

        // Note: Rules and selections come from be-macro-bottleneck-core (atomic_rules + rule_selections)

        private BottleneckResponse fromDetectionResults(List<BottleneckDetectionResult> results) {
                List<BottleneckItem> prItems = new ArrayList<>();
                List<BottleneckItem> commitItems = new ArrayList<>();
                for (BottleneckDetectionResult r : results) {
                        BottleneckItem item = toBottleneckItem(r);
                        if ("PR".equals(r.getSubjectType())) {
                                prItems.add(item);
                        } else {
                                commitItems.add(item);
                        }
                }
                prItems.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));
                commitItems.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));
                List<OkStatus> okStatuses = buildOkStatuses(prItems, commitItems);
                BottleneckSummary summary = calculateSummary(prItems, commitItems, okStatuses);
                return BottleneckResponse.builder()
                                .summary(summary)
                                .prBottlenecks(prItems)
                                .commitBottlenecks(commitItems)
                                .okStatuses(okStatuses)
                                .build();
        }

        private BottleneckItem toBottleneckItem(BottleneckDetectionResult r) {
                BottleneckType type = BottleneckType.valueOf(r.getRuleCode());
                BottleneckSeverity severity = BottleneckSeverity.valueOf(r.getSeverity());
                String title = messageResolver.getTitle(type);
                List<AffectedPrItem> affectedPrs = null;
                List<AffectedFileItem> affectedFiles = null;
                List<AffectedCommitItem> affectedCommits = null;
                if (r.getPayload() != null) {
                        if (r.getPayload().get("affectedPrs") != null) {
                                affectedPrs = objectMapper.convertValue(r.getPayload().get("affectedPrs"), new TypeReference<>() {});
                        }
                        if (r.getPayload().get("affectedFiles") != null) {
                                affectedFiles = objectMapper.convertValue(r.getPayload().get("affectedFiles"), new TypeReference<>() {});
                        }
                        if (r.getPayload().get("affectedCommits") != null) {
                                affectedCommits = objectMapper.convertValue(r.getPayload().get("affectedCommits"), new TypeReference<>() {});
                        }
                }
                return BottleneckItem.builder()
                                .type(type)
                                .severity(severity)
                                .title(title)
                                .description(r.getRootCauseMessage())
                                .affectedCount(r.getAffectedCount())
                                .affectedPrs(affectedPrs)
                                .affectedFiles(affectedFiles)
                                .affectedCommits(affectedCommits)
                                .build();
        }

        /**
         * Builds API response from standard-format DTOs (from core persistence).
         */
        public BottleneckResponse buildResponseFromFormat(List<BottleneckResultDto> dtos) {
                if (dtos == null || dtos.isEmpty()) {
                        return BottleneckResponse.builder()
                                        .summary(BottleneckSummary.empty())
                                        .prBottlenecks(List.of())
                                        .commitBottlenecks(List.of())
                                        .okStatuses(List.of())
                                        .build();
                }
                List<BottleneckDetectionResult> list = dtos.stream().map(this::dtoToResult).collect(Collectors.toList());
                return fromDetectionResults(list);
        }

        private BottleneckDetectionResult dtoToResult(BottleneckResultDto dto) {
                return BottleneckDetectionResult.builder()
                                .developmentAnalysisId(dto.getContextId())
                                .ruleCode(dto.getRuleCode())
                                .severity(dto.getSeverity())
                                .rootCauseMessage(dto.getRootCauseMessage())
                                .subjectType(dto.getSubjectType())
                                .subjectId(dto.getSubjectId())
                                .affectedCount(dto.getAffectedCount())
                                .payload(dto.getPayload())
                                .detectedAt(dto.getDetectedAt())
                                .dateRangeStart(dto.getDateRangeStart())
                                .dateRangeEnd(dto.getDateRangeEnd())
                                .build();
        }

        @Transactional(readOnly = true)
        public BottleneckResponse detectBottlenecks(UUID analysisId, LocalDate startDate, LocalDate endDate) {
                log.info("Detecting bottlenecks for analysis {} from {} to {}", analysisId, startDate, endDate);

                DevelopmentAnalysis analysis = developmentAnalysisRepository.findById(analysisId)
                                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));

                EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(analysisId);

                RuleSelections ruleSelections = loadRuleSelections(analysisId);

                Instant startInstant = startDate.atStartOfDay().toInstant(ZoneOffset.UTC);
                Instant endInstant = endDate.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

                PullRequestFilterCriteria.PullRequestFilterCriteriaBuilder prBuilder = PullRequestFilterCriteria
                                .builder()
                                .developmentAnalysisId(analysis.getId())
                                .createdAtFrom(startInstant)
                                .createdAtTo(endInstant);
                String selectionMode = analysis.getSelectionMode();
                if ("SINGLE_REPO".equals(selectionMode) ||
                                (selectionMode == null && analysis.getRepositoryFullName() != null
                                                && !"*".equals(analysis.getRepositoryFullName()))) {
                        prBuilder.targetRepoFullName(analysis.getRepositoryFullName());
                } else if ("FILTER_BY_ORG".equals(selectionMode) && analysis.getOrganization() != null) {
                        prBuilder.targetRepoFullNamePrefix(analysis.getOrganization() + "/");
                }
                List<PullRequest> prs = pullRequestRepository.find(prBuilder.build(),
                                org.springframework.data.domain.Pageable.unpaged()).getContent();

                CommitFilterCriteria.CommitFilterCriteriaBuilder commitBuilder = CommitFilterCriteria.builder()
                                .developmentAnalysisId(analysisId)
                                .authorDateFrom(startInstant)
                                .authorDateTo(endInstant);
                if ("SINGLE_REPO".equals(selectionMode) ||
                                (selectionMode == null && analysis.getRepositoryFullName() != null
                                                && !"*".equals(analysis.getRepositoryFullName()))) {
                        commitBuilder.repositoryFullName(analysis.getRepositoryFullName());
                } else if ("FILTER_BY_ORG".equals(selectionMode) && analysis.getOrganization() != null) {
                        commitBuilder.repositoryFullNamePrefix(analysis.getOrganization() + "/");
                }
                List<Commit> commits = commitRepository.find(commitBuilder.build(),
                                org.springframework.data.domain.Pageable.unpaged()).getContent();

                // Detect PR bottlenecks (only for enabled rules)
                List<BottleneckItem> prBottlenecks = detectPrBottlenecks(prs, settings, ruleSelections);

                // Detect commit bottlenecks (only for enabled rules)
                List<BottleneckItem> commitBottlenecks = detectCommitBottlenecks(commits, settings, ruleSelections);

                // Build OK statuses
                List<OkStatus> okStatuses = buildOkStatuses(prBottlenecks, commitBottlenecks);

                // Calculate summary
                BottleneckSummary summary = calculateSummary(prBottlenecks, commitBottlenecks, okStatuses);

                return BottleneckResponse.builder()
                                .summary(summary)
                                .prBottlenecks(prBottlenecks)
                                .commitBottlenecks(commitBottlenecks)
                                .okStatuses(okStatuses)
                                .build();
        }

        /**
         * Loads rule selections for an analysis from bottleneck-core (rule_selections, scope ANALYIS).
         */
        private RuleSelections loadRuleSelections(UUID analysisId) {
                List<RuleEvaluationService.AtomicRuleWithSelection> rulesWithSelections = ruleEvaluationService
                                .getAtomicRulesWithSelections("ANALYSIS", analysisId);

                Map<String, RuleConfig> configs = new HashMap<>();
                for (RuleEvaluationService.AtomicRuleWithSelection r : rulesWithSelections) {
                        String ruleCode = r.getRule().getCode();
                        configs.put(ruleCode, RuleConfig.builder()
                                        .enabled(r.isEnabled())
                                        .threshold(r.getEffectiveThreshold())
                                        .warningThreshold(r.getEffectiveWarningThreshold())
                                        .criticalThreshold(r.getEffectiveCriticalThreshold())
                                        .build());
                }
                return new RuleSelections(configs);
        }

        @lombok.Builder
        private record RuleConfig(boolean enabled, Double threshold, Double warningThreshold,
                        Double criticalThreshold) {
        }

        /**
         * Holds rule configurations loaded from DB.
         * All thresholds come from atomic_rules table - no hardcoded defaults.
         */
        private record RuleSelections(Map<String, RuleConfig> configs) {
                boolean isEnabled(String ruleCode) {
                        RuleConfig config = configs.get(ruleCode);
                        return config != null && config.enabled();
                }

                /**
                 * Gets threshold value from DB. Throws if rule not found.
                 */
                Double getThreshold(String ruleCode) {
                        RuleConfig config = configs.get(ruleCode);
                        if (config == null || config.threshold() == null) {
                                throw new IllegalStateException(
                                                "Rule not found or threshold not configured: " + ruleCode);
                        }
                        return config.threshold();
                }

                /**
                 * Gets warning threshold from DB. Throws if rule not found.
                 */
                Double getWarningThreshold(String ruleCode) {
                        RuleConfig config = configs.get(ruleCode);
                        if (config == null || config.warningThreshold() == null) {
                                throw new IllegalStateException(
                                                "Rule not found or warning threshold not configured: " + ruleCode);
                        }
                        return config.warningThreshold();
                }

                /**
                 * Gets critical threshold from DB. Throws if rule not found.
                 */
                Double getCriticalThreshold(String ruleCode) {
                        RuleConfig config = configs.get(ruleCode);
                        if (config == null || config.criticalThreshold() == null) {
                                throw new IllegalStateException(
                                                "Rule not found or critical threshold not configured: " + ruleCode);
                        }
                        return config.criticalThreshold();
                }
        }

        private List<BottleneckItem> detectPrBottlenecks(List<PullRequest> prs, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                List<BottleneckItem> bottlenecks = new ArrayList<>();

                // 1. Slow Pickup
                if (ruleSelections.isEnabled("SLOW_PICKUP")) {
                        BottleneckItem slowPickup = detectSlowPickup(prs, settings, ruleSelections);
                        if (slowPickup != null)
                                bottlenecks.add(slowPickup);
                }

                // 2. Long Review
                if (ruleSelections.isEnabled("LONG_REVIEW")) {
                        BottleneckItem longReview = detectLongReview(prs, settings, ruleSelections);
                        if (longReview != null)
                                bottlenecks.add(longReview);
                }

                // 3. Oversized PRs
                if (ruleSelections.isEnabled("OVERSIZED_PR")) {
                        BottleneckItem oversized = detectOversizedPrs(prs, settings, ruleSelections);
                        if (oversized != null)
                                bottlenecks.add(oversized);
                }

                // 4. Ping-Pong Reviews
                if (ruleSelections.isEnabled("PING_PONG")) {
                        BottleneckItem pingPong = detectPingPong(prs, ruleSelections);
                        if (pingPong != null)
                                bottlenecks.add(pingPong);
                }

                // 5. Stale PRs
                if (ruleSelections.isEnabled("STALE_PR")) {
                        BottleneckItem stale = detectStalePrs(prs, ruleSelections);
                        if (stale != null)
                                bottlenecks.add(stale);
                }

                // ========== NEW PR QUALITY BOTTLENECKS ==========

                // 6. Too Many Files
                if (ruleSelections.isEnabled("TOO_MANY_FILES")) {
                        BottleneckItem tooManyFiles = detectTooManyFiles(prs, ruleSelections);
                        if (tooManyFiles != null)
                                bottlenecks.add(tooManyFiles);
                }

                // 7. Self-Merge
                if (ruleSelections.isEnabled("SELF_MERGE")) {
                        BottleneckItem selfMerge = detectSelfMerge(prs, ruleSelections);
                        if (selfMerge != null)
                                bottlenecks.add(selfMerge);
                }

                // 8. Single Reviewer
                if (ruleSelections.isEnabled("SINGLE_REVIEWER")) {
                        BottleneckItem singleReviewer = detectSingleReviewer(prs, ruleSelections);
                        if (singleReviewer != null)
                                bottlenecks.add(singleReviewer);
                }

                // 9. No Reviewer (Phase 2)
                if (ruleSelections.isEnabled("NO_REVIEWER")) {
                        BottleneckItem noReviewer = detectNoReviewer(prs, ruleSelections);
                        if (noReviewer != null)
                                bottlenecks.add(noReviewer);
                }

                // 10. Reviewer Overload (Phase 2)
                if (ruleSelections.isEnabled("REVIEWER_OVERLOAD")) {
                        BottleneckItem reviewerOverload = detectReviewerOverload(prs, ruleSelections);
                        if (reviewerOverload != null)
                                bottlenecks.add(reviewerOverload);
                }

                // 11. High Rework (Phase 3)
                if (ruleSelections.isEnabled("HIGH_REWORK")) {
                        BottleneckItem highRework = detectHighRework(prs, ruleSelections);
                        if (highRework != null)
                                bottlenecks.add(highRework);
                }

                // 12. Rubber Stamp (Phase 3)
                if (ruleSelections.isEnabled("RUBBER_STAMP")) {
                        BottleneckItem rubberStamp = detectRubberStamp(prs, ruleSelections);
                        if (rubberStamp != null)
                                bottlenecks.add(rubberStamp);
                }

                // Sort by severity
                bottlenecks.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));

                return bottlenecks;
        }

        private BottleneckItem detectSlowPickup(List<PullRequest> prs, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                int targetHours = ruleSelections.getThreshold("SLOW_PICKUP").intValue();
                int criticalThreshold = ruleSelections.getCriticalThreshold("SLOW_PICKUP").intValue();

                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.hasComputedMetrics())
                                .filter(pr -> {
                                        Double pickupHours = pr.getComputedMetrics().timeToFirstReviewHours();
                                        return pickupHours != null && pickupHours > targetHours;
                                })
                                .sorted((a, b) -> {
                                        Double aHours = a.getComputedMetrics().timeToFirstReviewHours();
                                        Double bHours = b.getComputedMetrics().timeToFirstReviewHours();
                                        return Double.compare(bHours != null ? bHours : 0, aHours != null ? aHours : 0);
                                })
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                boolean hasCritical = affected.stream()
                                .anyMatch(pr -> {
                                        Double hours = pr.getComputedMetrics().timeToFirstReviewHours();
                                        return hours != null && hours > criticalThreshold;
                                });

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value(pr.getComputedMetrics().timeToFirstReviewHours())
                                                .unit("hours")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.SLOW_PICKUP)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.SLOW_PICKUP))
                                .description(affected.size() + " PRs waited >" + targetHours
                                                + " hours for first review")
                                .target(targetHours + " hours")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        private BottleneckItem detectLongReview(List<PullRequest> prs, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                int targetHours = ruleSelections.getThreshold("LONG_REVIEW").intValue();
                int criticalThreshold = ruleSelections.getCriticalThreshold("LONG_REVIEW").intValue();

                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.hasComputedMetrics())
                                .filter(pr -> {
                                        Double totalHours = pr.getComputedMetrics().timeToMergeHours();
                                        return totalHours != null && totalHours > targetHours;
                                })
                                .sorted((a, b) -> {
                                        Double aHours = a.getComputedMetrics().timeToMergeHours();
                                        Double bHours = b.getComputedMetrics().timeToMergeHours();
                                        return Double.compare(bHours != null ? bHours : 0, aHours != null ? aHours : 0);
                                })
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                boolean hasCritical = affected.stream()
                                .anyMatch(pr -> {
                                        Double hours = pr.getComputedMetrics().timeToMergeHours();
                                        return hours != null && hours > criticalThreshold;
                                });

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value(pr.getComputedMetrics().timeToMergeHours())
                                                .unit("hours")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.LONG_REVIEW)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.LONG_REVIEW))
                                .description(affected.size() + " PRs took >" + targetHours + " hours to merge")
                                .target(targetHours + " hours")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        private BottleneckItem detectOversizedPrs(List<PullRequest> prs, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                int largePrLines = ruleSelections.getThreshold("OVERSIZED_PR").intValue();

                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.hasComputedMetrics())
                                .filter(pr -> pr.getComputedMetrics().isOversized())
                                .sorted((a, b) -> Integer.compare(
                                                b.getComputedMetrics().totalLinesChanged(),
                                                a.getComputedMetrics().totalLinesChanged()))
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                boolean hasCritical = affected.stream()
                                .anyMatch(pr -> pr.getComputedMetrics().sizeCategory() == PrSizeCategory.XLARGE);

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value((double) pr.getComputedMetrics().totalLinesChanged())
                                                .unit("lines")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.OVERSIZED_PR)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.OVERSIZED_PR))
                                .description(affected.size() + " PRs exceed " + largePrLines + " lines")
                                .target("<" + settings.mediumPrMaxLines() + " lines for optimal review")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        private BottleneckItem detectPingPong(List<PullRequest> prs, RuleSelections ruleSelections) {
                int warningThreshold = ruleSelections.getWarningThreshold("PING_PONG").intValue();
                int criticalThreshold = ruleSelections.getCriticalThreshold("PING_PONG").intValue();

                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.hasComputedMetrics())
                                .filter(pr -> pr.getComputedMetrics().reviewRounds() >= warningThreshold)
                                .sorted((a, b) -> Integer.compare(
                                                b.getComputedMetrics().reviewRounds(),
                                                a.getComputedMetrics().reviewRounds()))
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                boolean hasCritical = affected.stream()
                                .anyMatch(pr -> pr.getComputedMetrics().reviewRounds() >= criticalThreshold);

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value((double) pr.getComputedMetrics().reviewRounds())
                                                .unit("rounds")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.PING_PONG)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.PING_PONG))
                                .description(affected.size() + " PRs have " + warningThreshold + "+ review rounds")
                                .target("<" + warningThreshold + " review rounds")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        private BottleneckItem detectStalePrs(List<PullRequest> prs, RuleSelections ruleSelections) {
                int warningDays = ruleSelections.getWarningThreshold("STALE_PR").intValue();
                int criticalDays = ruleSelections.getCriticalThreshold("STALE_PR").intValue();
                Instant now = Instant.now();

                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.getMergedAt() == null && pr.getClosedAt() == null) // Still open
                                .filter(pr -> {
                                        Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt()
                                                        : pr.getCreatedAt();
                                        long daysSinceActivity = ChronoUnit.DAYS.between(lastActivity, now);
                                        return daysSinceActivity >= warningDays;
                                })
                                .sorted((a, b) -> {
                                        Instant aActivity = a.getUpdatedAt() != null ? a.getUpdatedAt()
                                                        : a.getCreatedAt();
                                        Instant bActivity = b.getUpdatedAt() != null ? b.getUpdatedAt()
                                                        : b.getCreatedAt();
                                        return aActivity.compareTo(bActivity); // Oldest first
                                })
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                boolean hasCritical = affected.stream()
                                .anyMatch(pr -> {
                                        Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt()
                                                        : pr.getCreatedAt();
                                        return ChronoUnit.DAYS.between(lastActivity, now) >= criticalDays;
                                });

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> {
                                        Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt()
                                                        : pr.getCreatedAt();
                                        long days = ChronoUnit.DAYS.between(lastActivity, now);
                                        return AffectedPrItem.builder()
                                                        .id(pr.getId())
                                                        .number(pr.getNumber())
                                                        .title(pr.getTitle())
                                                        .author(pr.getAuthor() != null ? pr.getAuthor().name()
                                                                        : "Unknown")
                                                        .value((double) days)
                                                        .unit("days inactive")
                                                        .createdAt(pr.getCreatedAt())
                                                        .url(pr.getWebUrl())
                                                        .build();
                                })
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.STALE_PR)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.STALE_PR))
                                .description(affected.size() + " PRs with no activity for " + warningDays + "+ days")
                                .target("Activity within " + warningDays + " days")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        private List<BottleneckItem> detectCommitBottlenecks(List<Commit> commits, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                List<BottleneckItem> bottlenecks = new ArrayList<>();

                // 1. High Churn (by folder)
                if (ruleSelections.isEnabled("HIGH_CHURN")) {
                        BottleneckItem highChurn = detectHighChurn(commits, settings, ruleSelections);
                        if (highChurn != null)
                                bottlenecks.add(highChurn);
                }

                // 2. Large Commits
                if (ruleSelections.isEnabled("LARGE_COMMITS")) {
                        BottleneckItem largeCommits = detectLargeCommits(commits, settings, ruleSelections);
                        if (largeCommits != null)
                                bottlenecks.add(largeCommits);
                }

                // 3. Hot Files
                if (ruleSelections.isEnabled("HOT_FILES")) {
                        BottleneckItem hotFiles = detectHotFiles(commits, ruleSelections);
                        if (hotFiles != null)
                                bottlenecks.add(hotFiles);
                }

                // ========== NEW COMMIT QUALITY BOTTLENECKS ==========

                // 4. Poor Commit Messages
                if (ruleSelections.isEnabled("POOR_COMMIT_MSG")) {
                        BottleneckItem poorMessages = detectPoorCommitMessages(commits, settings, ruleSelections);
                        if (poorMessages != null)
                                bottlenecks.add(poorMessages);
                }

                // 5. After-Hours Commits
                if (ruleSelections.isEnabled("AFTER_HOURS")) {
                        BottleneckItem afterHours = detectAfterHoursCommits(commits, settings, ruleSelections);
                        if (afterHours != null)
                                bottlenecks.add(afterHours);
                }

                // 6. Weekend Work
                if (ruleSelections.isEnabled("WEEKEND_WORK")) {
                        BottleneckItem weekendWork = detectWeekendWork(commits, settings, ruleSelections);
                        if (weekendWork != null)
                                bottlenecks.add(weekendWork);
                }

                // 7. Fixup Commits (Phase 2)
                if (ruleSelections.isEnabled("FIXUP_COMMITS")) {
                        BottleneckItem fixupCommits = detectFixupCommits(commits, settings, ruleSelections);
                        if (fixupCommits != null)
                                bottlenecks.add(fixupCommits);
                }

                // 8. Knowledge Island (Phase 3)
                if (ruleSelections.isEnabled("KNOWLEDGE_ISLAND")) {
                        BottleneckItem knowledgeIsland = detectKnowledgeIsland(commits, ruleSelections);
                        if (knowledgeIsland != null)
                                bottlenecks.add(knowledgeIsland);
                }

                // 9. Continuous Work (Phase 3)
                if (ruleSelections.isEnabled("CONTINUOUS_WORK")) {
                        BottleneckItem continuousWork = detectContinuousWork(commits, ruleSelections);
                        if (continuousWork != null)
                                bottlenecks.add(continuousWork);
                }

                // Sort by severity
                bottlenecks.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));

                return bottlenecks;
        }

        private BottleneckItem detectHighChurn(List<Commit> commits, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                double warningPercent = ruleSelections.getWarningThreshold("HIGH_CHURN");
                double criticalPercent = ruleSelections.getCriticalThreshold("HIGH_CHURN");
                // Group commits by folder and calculate churn percentages
                Map<String, List<Commit>> byFolder = new HashMap<>();

                for (Commit commit : commits) {
                        // Extract folder from file changes
                        if (commit.getFileChanges() != null) {
                                for (var fileChange : commit.getFileChanges()) {
                                        String path = fileChange.getFilePath();
                                        String folder = extractFolder(path);
                                        byFolder.computeIfAbsent(folder, k -> new ArrayList<>()).add(commit);
                                }
                        }
                }

                // Find folders with high churn
                List<AffectedFileItem> affectedFolders = new ArrayList<>();
                boolean hasCritical = false;

                for (Map.Entry<String, List<Commit>> entry : byFolder.entrySet()) {
                        String folder = entry.getKey();
                        List<Commit> folderCommits = entry.getValue();

                        // Calculate average churn for folder
                        double avgChurn = folderCommits.stream()
                                        .mapToDouble(c -> commitMetricsCalculator.calculate(c, settings)
                                                        .toWorkTypeBreakdown()
                                                        .churnPercentage())
                                        .average()
                                        .orElse(0.0);

                        if (avgChurn >= warningPercent) {
                                affectedFolders.add(AffectedFileItem.builder()
                                                .path(folder)
                                                .changeCount(folderCommits.size())
                                                .period("period")
                                                .churnPercent(avgChurn)
                                                .build());

                                if (avgChurn >= criticalPercent) {
                                        hasCritical = true;
                                }
                        }
                }

                if (affectedFolders.isEmpty())
                        return null;

                // Sort by churn percentage
                affectedFolders.sort((a, b) -> Double.compare(b.getChurnPercent(), a.getChurnPercent()));
                List<AffectedFileItem> topFolders = affectedFolders.stream().limit(10).toList();

                String topFolder = topFolders.get(0).getPath();
                double topChurn = topFolders.get(0).getChurnPercent();

                return BottleneckItem.builder()
                                .type(BottleneckType.HIGH_CHURN)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title("High Churn in " + topFolder)
                                .description(String.format("%.0f%% churn rate", topChurn))
                                .comparison("Target: <" + warningPercent + "%")
                                .affectedCount(topFolders.size())
                                .affectedFiles(topFolders)
                                .build();
        }

        private BottleneckItem detectLargeCommits(List<Commit> commits, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                int warningLines = ruleSelections.getWarningThreshold("LARGE_COMMITS").intValue();
                int criticalLines = ruleSelections.getCriticalThreshold("LARGE_COMMITS").intValue();

                List<Commit> affected = commits.stream()
                                .filter(c -> {
                                        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(c, settings);
                                        int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                                        return totalLines >= warningLines;
                                })
                                .sorted((a, b) -> {
                                        GitWorkTypeMetrics ma = commitMetricsCalculator.calculate(a, settings);
                                        int aLines = ma.linesAdded() + ma.linesDeleted();
                                        GitWorkTypeMetrics mb = commitMetricsCalculator.calculate(b, settings);
                                        int bLines = mb.linesAdded() + mb.linesDeleted();
                                        return Integer.compare(bLines, aLines);
                                })
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                boolean hasCritical = affected.stream()
                                .anyMatch(c -> {
                                        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(c, settings);
                                        int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                                        return totalLines >= criticalLines;
                                });

                List<AffectedCommitItem> affectedItems = affected.stream()
                                .map(c -> {
                                        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(c, settings);
                                        return AffectedCommitItem.builder()
                                                        .sha(c.shortSha())
                                                        .message(truncate(c.getMessage(), 50))
                                                        .author(c.getAuthor() != null ? c.getAuthor().name()
                                                                        : "Unknown")
                                                        .linesChanged(metrics.linesAdded() + metrics.linesDeleted())
                                                        .additions(metrics.linesAdded())
                                                        .deletions(metrics.linesDeleted())
                                                        .authorDate(c.getAuthorDate())
                                                        .build();
                                })
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.LARGE_COMMITS)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.LARGE_COMMITS))
                                .description(affected.size() + " commits with " + warningLines + "+ lines")
                                .target("<" + warningLines + " lines per commit")
                                .affectedCount(affected.size())
                                .affectedCommits(affectedItems)
                                .build();
        }

        private BottleneckItem detectHotFiles(List<Commit> commits, RuleSelections ruleSelections) {
                int hotFileThreshold = ruleSelections.getWarningThreshold("HOT_FILES").intValue();

                // Count file changes
                Map<String, Integer> fileChangeCounts = new HashMap<>();

                for (Commit commit : commits) {
                        if (commit.getFileChanges() != null) {
                                for (var fileChange : commit.getFileChanges()) {
                                        String path = fileChange.getFilePath();
                                        fileChangeCounts.merge(path, 1, Integer::sum);
                                }
                        }
                }

                // Find hot files
                List<AffectedFileItem> hotFiles = fileChangeCounts.entrySet().stream()
                                .filter(e -> e.getValue() >= hotFileThreshold)
                                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                                .limit(10)
                                .map(e -> AffectedFileItem.builder()
                                                .path(e.getKey())
                                                .changeCount(e.getValue())
                                                .period("analysis period")
                                                .build())
                                .toList();

                if (hotFiles.isEmpty())
                        return null;

                return BottleneckItem.builder()
                                .type(BottleneckType.HOT_FILES)
                                .severity(BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.HOT_FILES))
                                .description(hotFiles.size() + " files changed " + hotFileThreshold + "+ times")
                                .target("Stable files")
                                .affectedCount(hotFiles.size())
                                .affectedFiles(hotFiles)
                                .build();
        }

        private List<OkStatus> buildOkStatuses(List<BottleneckItem> prBottlenecks,
                        List<BottleneckItem> commitBottlenecks) {
                List<OkStatus> okStatuses = new ArrayList<>();

                // Check PR bottleneck types
                Set<BottleneckType> detectedPrTypes = prBottlenecks.stream()
                                .map(BottleneckItem::getType)
                                .collect(Collectors.toSet());

                for (BottleneckType type : BottleneckType.values()) {
                        if (type.isPrBottleneck() && !detectedPrTypes.contains(type)) {
                                okStatuses.add(OkStatus.builder()
                                                .type(type)
                                                .title("No " + messageResolver.getTitle(type))
                                                .build());
                        }
                }

                // Check Commit bottleneck types
                Set<BottleneckType> detectedCommitTypes = commitBottlenecks.stream()
                                .map(BottleneckItem::getType)
                                .collect(Collectors.toSet());

                for (BottleneckType type : BottleneckType.values()) {
                        if (type.isCommitBottleneck() && !detectedCommitTypes.contains(type)) {
                                okStatuses.add(OkStatus.builder()
                                                .type(type)
                                                .title("No " + messageResolver.getTitle(type))
                                                .build());
                        }
                }

                return okStatuses;
        }

        private BottleneckSummary calculateSummary(
                        List<BottleneckItem> prBottlenecks,
                        List<BottleneckItem> commitBottlenecks,
                        List<OkStatus> okStatuses) {

                List<BottleneckItem> allBottlenecks = new ArrayList<>();
                allBottlenecks.addAll(prBottlenecks);
                allBottlenecks.addAll(commitBottlenecks);

                int criticalCount = (int) allBottlenecks.stream()
                                .filter(b -> b.getSeverity() == BottleneckSeverity.CRITICAL)
                                .count();
                int warningCount = (int) allBottlenecks.stream()
                                .filter(b -> b.getSeverity() == BottleneckSeverity.WARNING)
                                .count();
                int infoCount = (int) allBottlenecks.stream()
                                .filter(b -> b.getSeverity() == BottleneckSeverity.INFO)
                                .count();

                return BottleneckSummary.builder()
                                .criticalCount(criticalCount)
                                .warningCount(warningCount)
                                .infoCount(infoCount)
                                .okCount(okStatuses.size())
                                .build();
        }

        private String extractFolder(String path) {
                if (path == null || !path.contains("/")) {
                        return "/";
                }
                int lastSlash = path.lastIndexOf('/');
                return path.substring(0, lastSlash);
        }

        private String truncate(String str, int maxLength) {
                if (str == null)
                        return "";
                if (str.length() <= maxLength)
                        return str;
                return str.substring(0, maxLength - 3) + "...";
        }

        // ========== PHASE 1: NEW PR QUALITY DETECTION METHODS ==========

        /**
         * Detects PRs with too many files changed.
         * Large file counts make reviews difficult and error-prone.
         */
        private BottleneckItem detectTooManyFiles(List<PullRequest> prs, RuleSelections ruleSelections) {
                int warningThreshold = ruleSelections.getWarningThreshold("TOO_MANY_FILES").intValue();
                int criticalThreshold = ruleSelections.getCriticalThreshold("TOO_MANY_FILES").intValue();

                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.hasComputedMetrics())
                                .filter(pr -> pr.getComputedMetrics().filesChanged() >= warningThreshold)
                                .sorted((a, b) -> Integer.compare(
                                                b.getComputedMetrics().filesChanged(),
                                                a.getComputedMetrics().filesChanged()))
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                boolean hasCritical = affected.stream()
                                .anyMatch(pr -> pr.getComputedMetrics().filesChanged() >= criticalThreshold);

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value((double) pr.getComputedMetrics().filesChanged())
                                                .unit("files")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.TOO_MANY_FILES)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.TOO_MANY_FILES))
                                .description(affected.size() + " PRs have " + warningThreshold + "+ files changed")
                                .target("<" + warningThreshold + " files per PR")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        /**
         * Detects PRs merged by the author without external review.
         * Self-merges bypass the review process and reduce code quality.
         */
        private BottleneckItem detectSelfMerge(List<PullRequest> prs, RuleSelections ruleSelections) {
                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.getMergedAt() != null)
                                .filter(pr -> pr.getMergedBy() != null && pr.getAuthor() != null)
                                .filter(pr -> pr.getMergedBy().equals(pr.getAuthor().name()) ||
                                                pr.getMergedBy().equals(pr.getAuthor().email()))
                                .filter(pr -> CollectionUtils.isEmpty(pr.getReviews()))
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value(1.0)
                                                .unit("self-merged")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.SELF_MERGE)
                                .severity(BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.SELF_MERGE))
                                .description(affected.size() + " PRs merged by author without review")
                                .target("All PRs should have external review")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        /**
         * Detects PRs reviewed by only one person.
         * Single reviewer PRs have less diverse feedback.
         */
        private BottleneckItem detectSingleReviewer(List<PullRequest> prs, RuleSelections ruleSelections) {
                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.getMergedAt() != null)
                                .filter(pr -> CollectionUtils.isNotEmpty(pr.getReviews()))
                                .filter(pr -> pr.reviewerCount() == 1)
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value(1.0)
                                                .unit("reviewer")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.SINGLE_REVIEWER)
                                .severity(BottleneckSeverity.INFO)
                                .title(messageResolver.getTitle(BottleneckType.SINGLE_REVIEWER))
                                .description(affected.size() + " PRs had only one reviewer")
                                .target("2+ reviewers recommended for critical code")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        // ========== PHASE 1: NEW COMMIT QUALITY DETECTION METHODS ==========

        /**
         * Detects commits with very short or meaningless messages.
         * Good commit messages improve code maintainability.
         */
        private BottleneckItem detectPoorCommitMessages(List<Commit> commits, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                int minLength = ruleSelections.getWarningThreshold("POOR_COMMIT_MSG").intValue();
                int criticalLength = ruleSelections.getCriticalThreshold("POOR_COMMIT_MSG").intValue();

                List<Commit> affected = commits.stream()
                                .filter(c -> c.getMessage() != null)
                                .filter(c -> c.getMessage().trim().length() < minLength)
                                .sorted((a, b) -> Integer.compare(
                                                a.getMessage().trim().length(),
                                                b.getMessage().trim().length()))
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                boolean hasCritical = affected.stream()
                                .anyMatch(c -> c.getMessage().trim().length() < criticalLength);

                List<AffectedCommitItem> affectedItems = affected.stream()
                                .map(c -> {
                                        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(c, settings);
                                        return AffectedCommitItem.builder()
                                                        .sha(c.shortSha())
                                                        .message(c.getMessage() != null ? c.getMessage().trim()
                                                                        : "(empty)")
                                                        .author(c.getAuthor() != null ? c.getAuthor().name()
                                                                        : "Unknown")
                                                        .linesChanged(metrics.linesAdded() + metrics.linesDeleted())
                                                        .additions(metrics.linesAdded())
                                                        .deletions(metrics.linesDeleted())
                                                        .authorDate(c.getAuthorDate())
                                                        .build();
                                })
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.POOR_COMMIT_MSG)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.POOR_COMMIT_MSG))
                                .description(affected.size() + " commits with messages <" + minLength + " characters")
                                .target("Descriptive commit messages (>" + minLength + " chars)")
                                .affectedCount(affected.size())
                                .affectedCommits(affectedItems)
                                .build();
        }

        /**
         * Detects high percentage of commits made outside work hours (before 9am or
         * after 6pm).
         * Indicator of potential burnout or unsustainable work patterns.
         */
        private BottleneckItem detectAfterHoursCommits(List<Commit> commits, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                double warningPercent = ruleSelections.getWarningThreshold("AFTER_HOURS");
                double criticalPercent = ruleSelections.getCriticalThreshold("AFTER_HOURS");

                if (commits.isEmpty())
                        return null;

                // Count after-hours commits (before 9am or after 6pm local time)
                long afterHoursCount = commits.stream()
                                .filter(c -> c.getAuthorDate() != null)
                                .filter(c -> {
                                        int hour = c.getAuthorDate().atZone(java.time.ZoneId.systemDefault()).getHour();
                                        return hour < 9 || hour >= 18;
                                })
                                .count();

                double afterHoursPercent = (afterHoursCount * 100.0) / commits.size();

                if (afterHoursPercent < warningPercent)
                        return null;

                // Get sample of after-hours commits
                List<AffectedCommitItem> affectedItems = commits.stream()
                                .filter(c -> c.getAuthorDate() != null)
                                .filter(c -> {
                                        int hour = c.getAuthorDate().atZone(java.time.ZoneId.systemDefault()).getHour();
                                        return hour < 9 || hour >= 18;
                                })
                                .limit(10)
                                .map(c -> {
                                        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(c, settings);
                                        return AffectedCommitItem.builder()
                                                        .sha(c.shortSha())
                                                        .message(truncate(c.getMessage(), 50))
                                                        .author(c.getAuthor() != null ? c.getAuthor().name()
                                                                        : "Unknown")
                                                        .linesChanged(metrics.linesAdded() + metrics.linesDeleted())
                                                        .additions(metrics.linesAdded())
                                                        .deletions(metrics.linesDeleted())
                                                        .authorDate(c.getAuthorDate())
                                                        .build();
                                })
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.AFTER_HOURS)
                                .severity(afterHoursPercent >= criticalPercent ? BottleneckSeverity.CRITICAL
                                                : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.AFTER_HOURS))
                                .description(String.format("%.1f%% of commits made outside work hours (9am-6pm)",
                                                afterHoursPercent))
                                .target("<" + (int) warningPercent + "% after-hours commits")
                                .affectedCount((int) afterHoursCount)
                                .affectedCommits(affectedItems)
                                .build();
        }

        /**
         * Detects high percentage of commits made on weekends.
         * Indicator of potential work-life balance issues.
         */
        private BottleneckItem detectWeekendWork(List<Commit> commits, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                double warningPercent = ruleSelections.getWarningThreshold("WEEKEND_WORK");
                double criticalPercent = ruleSelections.getCriticalThreshold("WEEKEND_WORK");

                if (commits.isEmpty())
                        return null;

                // Count weekend commits (Saturday = 6, Sunday = 7)
                long weekendCount = commits.stream()
                                .filter(c -> c.getAuthorDate() != null)
                                .filter(c -> {
                                        java.time.DayOfWeek day = c.getAuthorDate()
                                                        .atZone(java.time.ZoneId.systemDefault()).getDayOfWeek();
                                        return day == java.time.DayOfWeek.SATURDAY || day == java.time.DayOfWeek.SUNDAY;
                                })
                                .count();

                double weekendPercent = (weekendCount * 100.0) / commits.size();

                if (weekendPercent < warningPercent)
                        return null;

                // Get sample of weekend commits
                List<AffectedCommitItem> affectedItems = commits.stream()
                                .filter(c -> c.getAuthorDate() != null)
                                .filter(c -> {
                                        java.time.DayOfWeek day = c.getAuthorDate()
                                                        .atZone(java.time.ZoneId.systemDefault()).getDayOfWeek();
                                        return day == java.time.DayOfWeek.SATURDAY || day == java.time.DayOfWeek.SUNDAY;
                                })
                                .limit(10)
                                .map(c -> {
                                        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(c, settings);
                                        return AffectedCommitItem.builder()
                                                        .sha(c.shortSha())
                                                        .message(truncate(c.getMessage(), 50))
                                                        .author(c.getAuthor() != null ? c.getAuthor().name()
                                                                        : "Unknown")
                                                        .linesChanged(metrics.linesAdded() + metrics.linesDeleted())
                                                        .additions(metrics.linesAdded())
                                                        .deletions(metrics.linesDeleted())
                                                        .authorDate(c.getAuthorDate())
                                                        .build();
                                })
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.WEEKEND_WORK)
                                .severity(weekendPercent >= criticalPercent ? BottleneckSeverity.CRITICAL
                                                : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.WEEKEND_WORK))
                                .description(String.format("%.1f%% of commits made on weekends", weekendPercent))
                                .target("<" + (int) warningPercent + "% weekend commits")
                                .affectedCount((int) weekendCount)
                                .affectedCommits(affectedItems)
                                .build();
        }

        // ========== PHASE 2: ADDITIONAL DETECTION METHODS ==========

        /**
         * Detects PRs that are merged without any reviewer assigned.
         * Critical quality risk - code bypasses review entirely.
         */
        private BottleneckItem detectNoReviewer(List<PullRequest> prs, RuleSelections ruleSelections) {
                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.getMergedAt() != null)
                                .filter(pr -> CollectionUtils.isEmpty(pr.getReviews()))
                                .filter(pr -> pr.reviewerCount() == 0)
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value(0.0)
                                                .unit("reviewers")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.NO_REVIEWER)
                                .severity(BottleneckSeverity.CRITICAL)
                                .title(messageResolver.getTitle(BottleneckType.NO_REVIEWER))
                                .description(affected.size() + " PRs merged without any reviewer")
                                .target("All PRs should have at least 1 reviewer")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        /**
         * Detects reviewers who are overloaded with too many PRs.
         * Creates bottleneck in review process and burnout risk.
         */
        private BottleneckItem detectReviewerOverload(List<PullRequest> prs, RuleSelections ruleSelections) {
                int warningThreshold = ruleSelections.getWarningThreshold("REVIEWER_OVERLOAD").intValue();
                int criticalThreshold = ruleSelections.getCriticalThreshold("REVIEWER_OVERLOAD").intValue();

                // Count PRs per reviewer
                Map<String, Long> reviewerCounts = new HashMap<>();
                for (PullRequest pr : prs) {
                        if (pr.getReviews() != null) {
                                pr.getReviews().stream()
                                                .filter(r -> r.getReviewer() != null)
                                                .map(r -> r.getReviewer().email())
                                                .distinct()
                                                .forEach(email -> reviewerCounts.merge(email, 1L, Long::sum));
                        }
                }

                // Find overloaded reviewers
                List<Map.Entry<String, Long>> overloaded = reviewerCounts.entrySet().stream()
                                .filter(e -> e.getValue() >= warningThreshold)
                                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                                .limit(10)
                                .toList();

                if (overloaded.isEmpty())
                        return null;

                boolean hasCritical = overloaded.stream()
                                .anyMatch(e -> e.getValue() >= criticalThreshold);

                // Build affected items as file items (reusing for reviewer info)
                List<AffectedFileItem> affectedItems = overloaded.stream()
                                .map(e -> AffectedFileItem.builder()
                                                .path(e.getKey())
                                                .changeCount(e.getValue().intValue())
                                                .period("analysis period")
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.REVIEWER_OVERLOAD)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.REVIEWER_OVERLOAD))
                                .description(overloaded.size() + " reviewers handling " + warningThreshold + "+ PRs")
                                .target("<" + warningThreshold + " PRs per reviewer")
                                .affectedCount(overloaded.size())
                                .affectedFiles(affectedItems)
                                .build();
        }

        /**
         * Detects commits with fixup, wip, or temporary messages.
         * These should be squashed before merge.
         */
        private BottleneckItem detectFixupCommits(List<Commit> commits, EffectiveAnalysisSettings settings,
                        RuleSelections ruleSelections) {
                double warningPercent = ruleSelections.getWarningThreshold("FIXUP_COMMITS");
                double criticalPercent = ruleSelections.getCriticalThreshold("FIXUP_COMMITS");

                if (commits.isEmpty())
                        return null;

                // Pattern for fixup/wip commits
                java.util.regex.Pattern fixupPattern = java.util.regex.Pattern.compile(
                                "^(fixup|squash|wip|temp|tmp|fix|xxx|todo|hack|test commit|testing|debug|cleanup).*$",
                                java.util.regex.Pattern.CASE_INSENSITIVE);

                List<Commit> fixupCommits = commits.stream()
                                .filter(c -> c.getMessage() != null)
                                .filter(c -> fixupPattern.matcher(c.getMessage().trim().split("\\n")[0]).matches())
                                .toList();

                double fixupPercent = (fixupCommits.size() * 100.0) / commits.size();

                if (fixupPercent < warningPercent)
                        return null;

                List<AffectedCommitItem> affectedItems = fixupCommits.stream()
                                .limit(10)
                                .map(c -> {
                                        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(c, settings);
                                        return AffectedCommitItem.builder()
                                                        .sha(c.shortSha())
                                                        .message(truncate(c.getMessage(), 50))
                                                        .author(c.getAuthor() != null ? c.getAuthor().name()
                                                                        : "Unknown")
                                                        .linesChanged(metrics.linesAdded() + metrics.linesDeleted())
                                                        .additions(metrics.linesAdded())
                                                        .deletions(metrics.linesDeleted())
                                                        .authorDate(c.getAuthorDate())
                                                        .build();
                                })
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.FIXUP_COMMITS)
                                .severity(fixupPercent >= criticalPercent ? BottleneckSeverity.WARNING
                                                : BottleneckSeverity.INFO)
                                .title(messageResolver.getTitle(BottleneckType.FIXUP_COMMITS))
                                .description(String.format("%.1f%% of commits are fixup/wip commits", fixupPercent))
                                .target("Squash fixup commits before merge")
                                .affectedCount(fixupCommits.size())
                                .affectedCommits(affectedItems)
                                .build();
        }

        // ========== PHASE 3: COMPLEX DETECTION METHODS ==========

        /**
         * Detects PRs with high rework rate (many review rounds indicating initial
         * quality issues).
         * Based on review rounds as proxy for rework.
         */
        private BottleneckItem detectHighRework(List<PullRequest> prs, RuleSelections ruleSelections) {
                double warningPercent = ruleSelections.getWarningThreshold("HIGH_REWORK");
                double criticalPercent = ruleSelections.getCriticalThreshold("HIGH_REWORK");

                // Count PRs with high rework (3+ review rounds)
                long highReworkCount = prs.stream()
                                .filter(pr -> pr.hasComputedMetrics())
                                .filter(pr -> pr.getComputedMetrics().reviewRounds() >= 3)
                                .count();

                if (prs.isEmpty())
                        return null;

                double reworkPercent = (highReworkCount * 100.0) / prs.size();

                if (reworkPercent < warningPercent)
                        return null;

                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.hasComputedMetrics())
                                .filter(pr -> pr.getComputedMetrics().reviewRounds() >= 3)
                                .sorted((a, b) -> Integer.compare(
                                                b.getComputedMetrics().reviewRounds(),
                                                a.getComputedMetrics().reviewRounds()))
                                .limit(10)
                                .toList();

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value((double) pr.getComputedMetrics().reviewRounds())
                                                .unit("review rounds")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.HIGH_REWORK)
                                .severity(reworkPercent >= criticalPercent ? BottleneckSeverity.CRITICAL
                                                : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.HIGH_REWORK))
                                .description(String.format("%.1f%% of PRs require significant rework (3+ rounds)",
                                                reworkPercent))
                                .target("<" + (int) warningPercent + "% rework rate")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        /**
         * Detects rubber stamp reviews - quick approvals on large PRs.
         * Uses first review time as proxy since we don't track exact review duration.
         */
        private BottleneckItem detectRubberStamp(List<PullRequest> prs, RuleSelections ruleSelections) {
                // Consider PRs with very fast approval (< 5 minutes) on large PRs (> 200 lines)
                int minLines = 200;
                int maxMinutesToReview = 5;

                List<PullRequest> affected = prs.stream()
                                .filter(pr -> pr.hasComputedMetrics())
                                .filter(pr -> pr.getComputedMetrics().totalLinesChanged() >= minLines)
                                .filter(pr -> {
                                        Double pickupHours = pr.getComputedMetrics().timeToFirstReviewHours();
                                        // If pickup time is very small (< 5 minutes = 0.083 hours), it might be rubber
                                        // stamp
                                        return pickupHours != null && pickupHours < (maxMinutesToReview / 60.0);
                                })
                                .filter(pr -> pr.approvalCount() > 0) // Must be approved
                                .limit(10)
                                .toList();

                if (affected.isEmpty())
                        return null;

                List<AffectedPrItem> affectedItems = affected.stream()
                                .map(pr -> AffectedPrItem.builder()
                                                .id(pr.getId())
                                                .number(pr.getNumber())
                                                .title(pr.getTitle())
                                                .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
                                                .value((double) pr.getComputedMetrics().totalLinesChanged())
                                                .unit("lines, quick approval")
                                                .createdAt(pr.getCreatedAt())
                                                .url(pr.getWebUrl())
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.RUBBER_STAMP)
                                .severity(BottleneckSeverity.CRITICAL)
                                .title(messageResolver.getTitle(BottleneckType.RUBBER_STAMP))
                                .description(affected.size() + " large PRs (>" + minLines
                                                + " lines) approved very quickly")
                                .target("Thorough review for large changes")
                                .affectedCount(affected.size())
                                .affectedPrs(affectedItems)
                                .build();
        }

        /**
         * Detects knowledge islands - files/folders modified by only one contributor.
         * Bus factor risk indicator.
         */
        private BottleneckItem detectKnowledgeIsland(List<Commit> commits, RuleSelections ruleSelections) {
                double warningPercent = ruleSelections.getWarningThreshold("KNOWLEDGE_ISLAND");
                double criticalPercent = ruleSelections.getCriticalThreshold("KNOWLEDGE_ISLAND");

                // Map files to their contributors
                Map<String, Set<String>> fileContributors = new HashMap<>();

                for (Commit commit : commits) {
                        if (commit.getFileChanges() != null && commit.getAuthor() != null) {
                                String author = commit.getAuthor().email();
                                for (var fileChange : commit.getFileChanges()) {
                                        fileContributors
                                                        .computeIfAbsent(fileChange.getFilePath(), k -> new HashSet<>())
                                                        .add(author);
                                }
                        }
                }

                // Find single-contributor files
                List<String> singleContributorFiles = fileContributors.entrySet().stream()
                                .filter(e -> e.getValue().size() == 1)
                                .map(Map.Entry::getKey)
                                .toList();

                if (fileContributors.isEmpty())
                        return null;

                double singleContributorPercent = (singleContributorFiles.size() * 100.0) / fileContributors.size();

                if (singleContributorPercent < warningPercent)
                        return null;

                List<AffectedFileItem> affectedItems = singleContributorFiles.stream()
                                .limit(10)
                                .map(path -> AffectedFileItem.builder()
                                                .path(path)
                                                .changeCount(1)
                                                .period("single contributor")
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.KNOWLEDGE_ISLAND)
                                .severity(singleContributorPercent >= criticalPercent ? BottleneckSeverity.CRITICAL
                                                : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.KNOWLEDGE_ISLAND))
                                .description(String.format("%.1f%% of files known by only one developer",
                                                singleContributorPercent))
                                .target("Share knowledge, pair programming")
                                .affectedCount(singleContributorFiles.size())
                                .affectedFiles(affectedItems)
                                .build();
        }

        /**
         * Detects continuous work patterns - developers working many consecutive days.
         * Burnout risk indicator.
         */
        private BottleneckItem detectContinuousWork(List<Commit> commits, RuleSelections ruleSelections) {
                int warningDays = ruleSelections.getWarningThreshold("CONTINUOUS_WORK").intValue();
                int criticalDays = ruleSelections.getCriticalThreshold("CONTINUOUS_WORK").intValue();

                // Group commits by author and date
                Map<String, Set<java.time.LocalDate>> authorWorkDays = new HashMap<>();

                for (Commit commit : commits) {
                        if (commit.getAuthor() != null && commit.getAuthorDate() != null) {
                                String author = commit.getAuthor().email();
                                java.time.LocalDate date = commit.getAuthorDate()
                                                .atZone(java.time.ZoneId.systemDefault())
                                                .toLocalDate();
                                authorWorkDays.computeIfAbsent(author, k -> new HashSet<>()).add(date);
                        }
                }

                // Find longest consecutive work streak for each author
                Map<String, Integer> authorMaxStreak = new HashMap<>();

                for (Map.Entry<String, Set<java.time.LocalDate>> entry : authorWorkDays.entrySet()) {
                        List<java.time.LocalDate> sortedDates = entry.getValue().stream()
                                        .sorted()
                                        .toList();

                        int maxStreak = 1;
                        int currentStreak = 1;

                        for (int i = 1; i < sortedDates.size(); i++) {
                                if (sortedDates.get(i).equals(sortedDates.get(i - 1).plusDays(1))) {
                                        currentStreak++;
                                        maxStreak = Math.max(maxStreak, currentStreak);
                                } else {
                                        currentStreak = 1;
                                }
                        }

                        authorMaxStreak.put(entry.getKey(), maxStreak);
                }

                // Find authors with concerning streaks
                List<Map.Entry<String, Integer>> concerningAuthors = authorMaxStreak.entrySet().stream()
                                .filter(e -> e.getValue() >= warningDays)
                                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                                .limit(10)
                                .toList();

                if (concerningAuthors.isEmpty())
                        return null;

                boolean hasCritical = concerningAuthors.stream()
                                .anyMatch(e -> e.getValue() >= criticalDays);

                List<AffectedFileItem> affectedItems = concerningAuthors.stream()
                                .map(e -> AffectedFileItem.builder()
                                                .path(e.getKey())
                                                .changeCount(e.getValue())
                                                .period("consecutive days")
                                                .build())
                                .toList();

                return BottleneckItem.builder()
                                .type(BottleneckType.CONTINUOUS_WORK)
                                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                                .title(messageResolver.getTitle(BottleneckType.CONTINUOUS_WORK))
                                .description(concerningAuthors.size() + " developers working " + warningDays
                                                + "+ consecutive days")
                                .target("Regular breaks, sustainable pace")
                                .affectedCount(concerningAuthors.size())
                                .affectedFiles(affectedItems)
                                .build();
        }
}
