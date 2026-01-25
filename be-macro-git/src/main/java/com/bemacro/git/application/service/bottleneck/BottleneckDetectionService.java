package com.bemacro.git.application.service.bottleneck;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.application.service.bottleneck.dto.*;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.settings.application.port.output.AnalysisRuleSelectionRepository;
import com.bemacro.settings.application.port.output.AtomicRuleRepository;
import com.bemacro.settings.domain.entity.AnalysisRuleSelection;
import com.bemacro.settings.domain.entity.AtomicRule;
import com.bemacro.settings.domain.valueobject.RuleType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    private final AnalysisRuleSelectionRepository ruleSelectionRepository;
    private final AtomicRuleRepository atomicRuleRepository;

    // Note: All thresholds come from DB (atomic_rules table in be-macro-settings module)
    // No hardcoded defaults here - single source of truth is the database

    @Transactional(readOnly = true)
    public BottleneckResponse detectBottlenecks(UUID analysisId, LocalDate startDate, LocalDate endDate) {
        log.info("Detecting bottlenecks for analysis {} from {} to {}", analysisId, startDate, endDate);

        // Get the analysis to find datasourceId
        DevelopmentAnalysis analysis = developmentAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));

        EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(analysisId);

        // Get enabled rule selections for this analysis
        RuleSelections ruleSelections = loadRuleSelections(analysisId);

        Instant startInstant = startDate.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant endInstant = endDate.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        // Fetch data using datasourceId and filter by date
        List<PullRequest> allPrs = pullRequestRepository.findByDatasourceId(analysis.getDatasourceId());
        List<PullRequest> prs = allPrs.stream()
                .filter(pr -> pr.getCreatedAt() != null)
                .filter(pr -> !pr.getCreatedAt().isBefore(startInstant) && pr.getCreatedAt().isBefore(endInstant))
                .collect(Collectors.toList());
        
        List<Commit> commits = commitRepository.findByDevelopmentAnalysisIdAndDateRange(
                analysisId, startInstant, endInstant);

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
     * Loads rule selections for an analysis, with fallback to defaults.
     */
    private RuleSelections loadRuleSelections(UUID analysisId) {
        List<AnalysisRuleSelection> selections = ruleSelectionRepository.findByAnalysisId(analysisId);
        List<AtomicRule> atomicRules = atomicRuleRepository.findAll();
        
        // Create a map of rule code to selection
        Map<String, RuleConfig> configs = new HashMap<>();
        
        // If no selections exist, use default atomic rules
        if (selections.isEmpty()) {
            for (AtomicRule rule : atomicRules) {
                configs.put(rule.getCode(), RuleConfig.builder()
                        .enabled(rule.isEnabledByDefault())
                        .threshold(rule.getDefaultValue())
                        .warningThreshold(rule.getWarningThreshold())
                        .criticalThreshold(rule.getCriticalThreshold())
                        .build());
            }
        } else {
            // Create a map of rule id to selection
            Map<UUID, AnalysisRuleSelection> selectionMap = selections.stream()
                    .filter(s -> s.getRuleType() == RuleType.ATOMIC)
                    .collect(Collectors.toMap(AnalysisRuleSelection::getRuleId, s -> s));
            
            for (AtomicRule rule : atomicRules) {
                AnalysisRuleSelection selection = selectionMap.get(rule.getId());
                if (selection != null) {
                    configs.put(rule.getCode(), RuleConfig.builder()
                            .enabled(selection.isEnabled())
                            .threshold(selection.getEffectiveThreshold(rule.getDefaultValue()))
                            .warningThreshold(selection.getEffectiveWarningThreshold(rule.getWarningThreshold()))
                            .criticalThreshold(selection.getEffectiveCriticalThreshold(rule.getCriticalThreshold()))
                            .build());
                } else {
                    configs.put(rule.getCode(), RuleConfig.builder()
                            .enabled(rule.isEnabledByDefault())
                            .threshold(rule.getDefaultValue())
                            .warningThreshold(rule.getWarningThreshold())
                            .criticalThreshold(rule.getCriticalThreshold())
                            .build());
                }
            }
        }
        
        return new RuleSelections(configs);
    }

    @lombok.Builder
    private record RuleConfig(boolean enabled, Double threshold, Double warningThreshold, Double criticalThreshold) {}
    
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
                throw new IllegalStateException("Rule not found or threshold not configured: " + ruleCode);
            }
            return config.threshold();
        }
        
        /**
         * Gets warning threshold from DB. Throws if rule not found.
         */
        Double getWarningThreshold(String ruleCode) {
            RuleConfig config = configs.get(ruleCode);
            if (config == null || config.warningThreshold() == null) {
                throw new IllegalStateException("Rule not found or warning threshold not configured: " + ruleCode);
            }
            return config.warningThreshold();
        }
        
        /**
         * Gets critical threshold from DB. Throws if rule not found.
         */
        Double getCriticalThreshold(String ruleCode) {
            RuleConfig config = configs.get(ruleCode);
            if (config == null || config.criticalThreshold() == null) {
                throw new IllegalStateException("Rule not found or critical threshold not configured: " + ruleCode);
            }
            return config.criticalThreshold();
        }
    }

    private List<BottleneckItem> detectPrBottlenecks(List<PullRequest> prs, EffectiveAnalysisSettings settings, RuleSelections ruleSelections) {
        List<BottleneckItem> bottlenecks = new ArrayList<>();

        // 1. Slow Pickup
        if (ruleSelections.isEnabled("SLOW_PICKUP")) {
            BottleneckItem slowPickup = detectSlowPickup(prs, settings, ruleSelections);
            if (slowPickup != null) bottlenecks.add(slowPickup);
        }

        // 2. Long Review
        if (ruleSelections.isEnabled("LONG_REVIEW")) {
            BottleneckItem longReview = detectLongReview(prs, settings, ruleSelections);
            if (longReview != null) bottlenecks.add(longReview);
        }

        // 3. Oversized PRs
        if (ruleSelections.isEnabled("OVERSIZED_PR")) {
            BottleneckItem oversized = detectOversizedPrs(prs, settings, ruleSelections);
            if (oversized != null) bottlenecks.add(oversized);
        }

        // 4. Ping-Pong Reviews
        if (ruleSelections.isEnabled("PING_PONG")) {
            BottleneckItem pingPong = detectPingPong(prs, ruleSelections);
            if (pingPong != null) bottlenecks.add(pingPong);
        }

        // 5. Stale PRs
        if (ruleSelections.isEnabled("STALE_PR")) {
            BottleneckItem stale = detectStalePrs(prs, ruleSelections);
            if (stale != null) bottlenecks.add(stale);
        }

        // Sort by severity
        bottlenecks.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));

        return bottlenecks;
    }

    private BottleneckItem detectSlowPickup(List<PullRequest> prs, EffectiveAnalysisSettings settings, RuleSelections ruleSelections) {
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

        if (affected.isEmpty()) return null;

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
                .title(BottleneckType.SLOW_PICKUP.getTitle())
                .description(affected.size() + " PRs waited >" + targetHours + " hours for first review")
                .target(targetHours + " hours")
                .affectedCount(affected.size())
                .affectedPrs(affectedItems)
                .build();
    }

    private BottleneckItem detectLongReview(List<PullRequest> prs, EffectiveAnalysisSettings settings, RuleSelections ruleSelections) {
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

        if (affected.isEmpty()) return null;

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
                .title(BottleneckType.LONG_REVIEW.getTitle())
                .description(affected.size() + " PRs took >" + targetHours + " hours to merge")
                .target(targetHours + " hours")
                .affectedCount(affected.size())
                .affectedPrs(affectedItems)
                .build();
    }

    private BottleneckItem detectOversizedPrs(List<PullRequest> prs, EffectiveAnalysisSettings settings, RuleSelections ruleSelections) {
        int largePrLines = ruleSelections.getThreshold("OVERSIZED_PR").intValue();

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> pr.getComputedMetrics().isOversized())
                .sorted((a, b) -> Integer.compare(
                        b.getComputedMetrics().totalLinesChanged(),
                        a.getComputedMetrics().totalLinesChanged()))
                .limit(10)
                .toList();

        if (affected.isEmpty()) return null;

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
                .title(BottleneckType.OVERSIZED_PR.getTitle())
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

        if (affected.isEmpty()) return null;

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
                .title(BottleneckType.PING_PONG.getTitle())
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
                    Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();
                    long daysSinceActivity = ChronoUnit.DAYS.between(lastActivity, now);
                    return daysSinceActivity >= warningDays;
                })
                .sorted((a, b) -> {
                    Instant aActivity = a.getUpdatedAt() != null ? a.getUpdatedAt() : a.getCreatedAt();
                    Instant bActivity = b.getUpdatedAt() != null ? b.getUpdatedAt() : b.getCreatedAt();
                    return aActivity.compareTo(bActivity); // Oldest first
                })
                .limit(10)
                .toList();

        if (affected.isEmpty()) return null;

        boolean hasCritical = affected.stream()
                .anyMatch(pr -> {
                    Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();
                    return ChronoUnit.DAYS.between(lastActivity, now) >= criticalDays;
                });

        List<AffectedPrItem> affectedItems = affected.stream()
                .map(pr -> {
                    Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();
                    long days = ChronoUnit.DAYS.between(lastActivity, now);
                    return AffectedPrItem.builder()
                            .id(pr.getId())
                            .number(pr.getNumber())
                            .title(pr.getTitle())
                            .author(pr.getAuthor() != null ? pr.getAuthor().name() : "Unknown")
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
                .title(BottleneckType.STALE_PR.getTitle())
                .description(affected.size() + " PRs with no activity for " + warningDays + "+ days")
                .target("Activity within " + warningDays + " days")
                .affectedCount(affected.size())
                .affectedPrs(affectedItems)
                .build();
    }

    private List<BottleneckItem> detectCommitBottlenecks(List<Commit> commits, EffectiveAnalysisSettings settings, RuleSelections ruleSelections) {
        List<BottleneckItem> bottlenecks = new ArrayList<>();

        // 1. High Churn (by folder)
        if (ruleSelections.isEnabled("HIGH_CHURN")) {
            BottleneckItem highChurn = detectHighChurn(commits, settings, ruleSelections);
            if (highChurn != null) bottlenecks.add(highChurn);
        }

        // 2. Large Commits
        if (ruleSelections.isEnabled("LARGE_COMMITS")) {
            BottleneckItem largeCommits = detectLargeCommits(commits, ruleSelections);
            if (largeCommits != null) bottlenecks.add(largeCommits);
        }

        // 3. Hot Files
        if (ruleSelections.isEnabled("HOT_FILES")) {
            BottleneckItem hotFiles = detectHotFiles(commits, ruleSelections);
            if (hotFiles != null) bottlenecks.add(hotFiles);
        }

        // Sort by severity
        bottlenecks.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));

        return bottlenecks;
    }

    private BottleneckItem detectHighChurn(List<Commit> commits, EffectiveAnalysisSettings settings, RuleSelections ruleSelections) {
        double warningPercent = ruleSelections.getWarningThreshold("HIGH_CHURN");
        double criticalPercent = ruleSelections.getCriticalThreshold("HIGH_CHURN");
        // Group commits by folder and calculate churn percentages
        Map<String, List<Commit>> byFolder = new HashMap<>();
        
        for (Commit commit : commits) {
            if (commit.getComputedMetrics() != null && commit.getComputedMetrics().workTypeBreakdown() != null) {
                // Extract folder from file changes
                if (commit.getFileChanges() != null) {
                    for (var fileChange : commit.getFileChanges()) {
                        String path = fileChange.getFilePath();
                        String folder = extractFolder(path);
                        byFolder.computeIfAbsent(folder, k -> new ArrayList<>()).add(commit);
                    }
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
                    .filter(c -> c.getComputedMetrics() != null && c.getComputedMetrics().workTypeBreakdown() != null)
                    .mapToDouble(c -> c.getComputedMetrics().workTypeBreakdown().churnPercentage())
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

        if (affectedFolders.isEmpty()) return null;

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

    private BottleneckItem detectLargeCommits(List<Commit> commits, RuleSelections ruleSelections) {
        int warningLines = ruleSelections.getWarningThreshold("LARGE_COMMITS").intValue();
        int criticalLines = ruleSelections.getCriticalThreshold("LARGE_COMMITS").intValue();
        
        List<Commit> affected = commits.stream()
                .filter(c -> c.getComputedMetrics() != null)
                .filter(c -> {
                    int totalLines = c.getComputedMetrics().totalAdditions() + c.getComputedMetrics().totalDeletions();
                    return totalLines >= warningLines;
                })
                .sorted((a, b) -> {
                    int aLines = a.getComputedMetrics().totalAdditions() + a.getComputedMetrics().totalDeletions();
                    int bLines = b.getComputedMetrics().totalAdditions() + b.getComputedMetrics().totalDeletions();
                    return Integer.compare(bLines, aLines);
                })
                .limit(10)
                .toList();

        if (affected.isEmpty()) return null;

        boolean hasCritical = affected.stream()
                .anyMatch(c -> {
                    int totalLines = c.getComputedMetrics().totalAdditions() + c.getComputedMetrics().totalDeletions();
                    return totalLines >= criticalLines;
                });

        List<AffectedCommitItem> affectedItems = affected.stream()
                .map(c -> AffectedCommitItem.builder()
                        .sha(c.shortSha())
                        .message(truncate(c.getMessage(), 50))
                        .author(c.getAuthor() != null ? c.getAuthor().name() : "Unknown")
                        .linesChanged(c.getComputedMetrics().totalAdditions() + c.getComputedMetrics().totalDeletions())
                        .additions(c.getComputedMetrics().totalAdditions())
                        .deletions(c.getComputedMetrics().totalDeletions())
                        .authorDate(c.getAuthorDate())
                        .build())
                .toList();

        return BottleneckItem.builder()
                .type(BottleneckType.LARGE_COMMITS)
                .severity(hasCritical ? BottleneckSeverity.CRITICAL : BottleneckSeverity.WARNING)
                .title(BottleneckType.LARGE_COMMITS.getTitle())
                .description(affected.size() + " commits with " + warningLines + "+ lines")
                .target("<" + warningLines + " lines per commit")
                .affectedCount(affected.size())
                .affectedCommits(affectedItems)
                .build();
    }

    private BottleneckItem detectHotFiles(List<Commit> commits, RuleSelections ruleSelections) {
        int hotFileThreshold = ruleSelections.getWarningThreshold("HOT_FILES").intValue();
        int criticalThreshold = ruleSelections.getCriticalThreshold("HOT_FILES").intValue();
        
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

        if (hotFiles.isEmpty()) return null;

        return BottleneckItem.builder()
                .type(BottleneckType.HOT_FILES)
                .severity(BottleneckSeverity.WARNING)
                .title(BottleneckType.HOT_FILES.getTitle())
                .description(hotFiles.size() + " files changed " + hotFileThreshold + "+ times")
                .target("Stable files")
                .affectedCount(hotFiles.size())
                .affectedFiles(hotFiles)
                .build();
    }

    private List<OkStatus> buildOkStatuses(List<BottleneckItem> prBottlenecks, List<BottleneckItem> commitBottlenecks) {
        List<OkStatus> okStatuses = new ArrayList<>();

        // Check PR bottleneck types
        Set<BottleneckType> detectedPrTypes = prBottlenecks.stream()
                .map(BottleneckItem::getType)
                .collect(Collectors.toSet());

        for (BottleneckType type : BottleneckType.values()) {
            if (type.isPrBottleneck() && !detectedPrTypes.contains(type)) {
                okStatuses.add(OkStatus.of(type));
            }
        }

        // Check Commit bottleneck types
        Set<BottleneckType> detectedCommitTypes = commitBottlenecks.stream()
                .map(BottleneckItem::getType)
                .collect(Collectors.toSet());

        for (BottleneckType type : BottleneckType.values()) {
            if (type.isCommitBottleneck() && !detectedCommitTypes.contains(type)) {
                okStatuses.add(OkStatus.of(type));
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
        if (str == null) return "";
        if (str.length() <= maxLength) return str;
        return str.substring(0, maxLength - 3) + "...";
    }
}
