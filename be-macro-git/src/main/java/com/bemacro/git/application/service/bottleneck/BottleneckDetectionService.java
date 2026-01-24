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

    // Bottleneck thresholds (some from settings, some hardcoded best practices)
    private static final int PING_PONG_WARNING_THRESHOLD = 3;
    private static final int PING_PONG_CRITICAL_THRESHOLD = 5;
    private static final int STALE_PR_WARNING_DAYS = 7;
    private static final int STALE_PR_CRITICAL_DAYS = 14;
    private static final double HIGH_CHURN_WARNING_PERCENT = 30.0;
    private static final double HIGH_CHURN_CRITICAL_PERCENT = 50.0;
    private static final int LARGE_COMMIT_WARNING_LINES = 500;
    private static final int LARGE_COMMIT_CRITICAL_LINES = 1000;
    private static final int HOT_FILE_THRESHOLD = 5;
    private static final int HOT_FILE_PERIOD_DAYS = 14;

    @Transactional(readOnly = true)
    public BottleneckResponse detectBottlenecks(UUID analysisId, LocalDate startDate, LocalDate endDate) {
        log.info("Detecting bottlenecks for analysis {} from {} to {}", analysisId, startDate, endDate);

        // Get the analysis to find datasourceId
        DevelopmentAnalysis analysis = developmentAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));

        EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(analysisId);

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

        // Detect PR bottlenecks
        List<BottleneckItem> prBottlenecks = detectPrBottlenecks(prs, settings);

        // Detect commit bottlenecks
        List<BottleneckItem> commitBottlenecks = detectCommitBottlenecks(commits, settings);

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

    private List<BottleneckItem> detectPrBottlenecks(List<PullRequest> prs, EffectiveAnalysisSettings settings) {
        List<BottleneckItem> bottlenecks = new ArrayList<>();

        // 1. Slow Pickup
        BottleneckItem slowPickup = detectSlowPickup(prs, settings);
        if (slowPickup != null) bottlenecks.add(slowPickup);

        // 2. Long Review
        BottleneckItem longReview = detectLongReview(prs, settings);
        if (longReview != null) bottlenecks.add(longReview);

        // 3. Oversized PRs
        BottleneckItem oversized = detectOversizedPrs(prs, settings);
        if (oversized != null) bottlenecks.add(oversized);

        // 4. Ping-Pong Reviews
        BottleneckItem pingPong = detectPingPong(prs);
        if (pingPong != null) bottlenecks.add(pingPong);

        // 5. Stale PRs
        BottleneckItem stale = detectStalePrs(prs);
        if (stale != null) bottlenecks.add(stale);

        // Sort by severity
        bottlenecks.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));

        return bottlenecks;
    }

    private BottleneckItem detectSlowPickup(List<PullRequest> prs, EffectiveAnalysisSettings settings) {
        int targetHours = settings.firstReviewTargetHours();
        int criticalThreshold = targetHours * 2;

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

    private BottleneckItem detectLongReview(List<PullRequest> prs, EffectiveAnalysisSettings settings) {
        int targetHours = settings.mergeTimeTargetHours();
        int criticalThreshold = targetHours * 2;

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

    private BottleneckItem detectOversizedPrs(List<PullRequest> prs, EffectiveAnalysisSettings settings) {
        int largePrLines = settings.largePrLines();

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

    private BottleneckItem detectPingPong(List<PullRequest> prs) {
        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.hasComputedMetrics())
                .filter(pr -> pr.getComputedMetrics().reviewRounds() >= PING_PONG_WARNING_THRESHOLD)
                .sorted((a, b) -> Integer.compare(
                        b.getComputedMetrics().reviewRounds(),
                        a.getComputedMetrics().reviewRounds()))
                .limit(10)
                .toList();

        if (affected.isEmpty()) return null;

        boolean hasCritical = affected.stream()
                .anyMatch(pr -> pr.getComputedMetrics().reviewRounds() >= PING_PONG_CRITICAL_THRESHOLD);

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
                .description(affected.size() + " PRs have " + PING_PONG_WARNING_THRESHOLD + "+ review rounds")
                .target("<3 review rounds")
                .affectedCount(affected.size())
                .affectedPrs(affectedItems)
                .build();
    }

    private BottleneckItem detectStalePrs(List<PullRequest> prs) {
        Instant now = Instant.now();

        List<PullRequest> affected = prs.stream()
                .filter(pr -> pr.getMergedAt() == null && pr.getClosedAt() == null) // Still open
                .filter(pr -> {
                    Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();
                    long daysSinceActivity = ChronoUnit.DAYS.between(lastActivity, now);
                    return daysSinceActivity >= STALE_PR_WARNING_DAYS;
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
                    return ChronoUnit.DAYS.between(lastActivity, now) >= STALE_PR_CRITICAL_DAYS;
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
                .description(affected.size() + " PRs with no activity for " + STALE_PR_WARNING_DAYS + "+ days")
                .target("Regular activity")
                .affectedCount(affected.size())
                .affectedPrs(affectedItems)
                .build();
    }

    private List<BottleneckItem> detectCommitBottlenecks(List<Commit> commits, EffectiveAnalysisSettings settings) {
        List<BottleneckItem> bottlenecks = new ArrayList<>();

        // 1. High Churn (by folder)
        BottleneckItem highChurn = detectHighChurn(commits, settings);
        if (highChurn != null) bottlenecks.add(highChurn);

        // 2. Large Commits
        BottleneckItem largeCommits = detectLargeCommits(commits);
        if (largeCommits != null) bottlenecks.add(largeCommits);

        // 3. Hot Files
        BottleneckItem hotFiles = detectHotFiles(commits);
        if (hotFiles != null) bottlenecks.add(hotFiles);

        // Sort by severity
        bottlenecks.sort(Comparator.comparing(b -> b.getSeverity().ordinal()));

        return bottlenecks;
    }

    private BottleneckItem detectHighChurn(List<Commit> commits, EffectiveAnalysisSettings settings) {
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

            if (avgChurn >= HIGH_CHURN_WARNING_PERCENT) {
                affectedFolders.add(AffectedFileItem.builder()
                        .path(folder)
                        .changeCount(folderCommits.size())
                        .period("period")
                        .churnPercent(avgChurn)
                        .build());

                if (avgChurn >= HIGH_CHURN_CRITICAL_PERCENT) {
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
                .comparison("Target: <" + HIGH_CHURN_WARNING_PERCENT + "%")
                .affectedCount(topFolders.size())
                .affectedFiles(topFolders)
                .build();
    }

    private BottleneckItem detectLargeCommits(List<Commit> commits) {
        List<Commit> affected = commits.stream()
                .filter(c -> c.getComputedMetrics() != null)
                .filter(c -> {
                    int totalLines = c.getComputedMetrics().totalAdditions() + c.getComputedMetrics().totalDeletions();
                    return totalLines >= LARGE_COMMIT_WARNING_LINES;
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
                    return totalLines >= LARGE_COMMIT_CRITICAL_LINES;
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
                .description(affected.size() + " commits with " + LARGE_COMMIT_WARNING_LINES + "+ lines")
                .target("<" + LARGE_COMMIT_WARNING_LINES + " lines per commit")
                .affectedCount(affected.size())
                .affectedCommits(affectedItems)
                .build();
    }

    private BottleneckItem detectHotFiles(List<Commit> commits) {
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
                .filter(e -> e.getValue() >= HOT_FILE_THRESHOLD)
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .limit(10)
                .map(e -> AffectedFileItem.builder()
                        .path(e.getKey())
                        .changeCount(e.getValue())
                        .period(HOT_FILE_PERIOD_DAYS + " days")
                        .build())
                .toList();

        if (hotFiles.isEmpty()) return null;

        return BottleneckItem.builder()
                .type(BottleneckType.HOT_FILES)
                .severity(BottleneckSeverity.WARNING)
                .title(BottleneckType.HOT_FILES.getTitle())
                .description(hotFiles.size() + " files changed " + HOT_FILE_THRESHOLD + "+ times")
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
