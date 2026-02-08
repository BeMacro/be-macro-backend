package com.bemacro.server.controller;

import com.bemacro.git.application.port.output.PrBottleneckRepository;
import com.bemacro.git.application.port.output.PullRequestCommitRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.bottleneck.dto.*;
import com.bemacro.git.domain.entity.PrBottleneck;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestCommit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller for PR Bottleneck endpoints.
 * Provides bottleneck summaries and drill-down capabilities.
 *
 * @author Ömer Karabaş
 */
@RestController
@RequestMapping("/api/v1/development-analyses/{analysisId}/metrics/pr")
@RequiredArgsConstructor
@Slf4j
public class PrBottleneckController {

    private final PrBottleneckRepository prBottleneckRepository;
    private final PullRequestRepository pullRequestRepository;
    private final PullRequestCommitRepository prCommitRepository;

    /**
     * Get PR bottleneck summary for analysis.
     * GET /api/v1/development-analyses/{analysisId}/metrics/pr/bottlenecks
     *
     * @param analysisId Development analysis ID
     * @param startDate  Start date for filtering (optional)
     * @param endDate    End date for filtering (optional)
     * @return Bottleneck summary with PR counts by type
     */
    @GetMapping("/bottlenecks")
    public ResponseEntity<PrBottleneckSummaryDto> getPrBottlenecks(
            @PathVariable UUID analysisId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate
    ) {
        log.debug("Getting PR bottlenecks for analysis {}, startDate={}, endDate={}", analysisId, startDate, endDate);

        // If no date range provided, use last 30 days
        if (startDate == null) {
            startDate = Instant.now().minus(java.time.temporal.ChronoUnit.DAYS.getDuration().multipliedBy(30));
        }
        if (endDate == null) {
            endDate = Instant.now();
        }

        // Get all bottlenecks for analysis in date range
        List<PrBottleneck> allBottlenecks = prBottleneckRepository.findByAnalysisIdAndDateRange(
                analysisId, startDate, endDate
        );

        // Group by type
        Map<String, List<PrBottleneck>> byType = allBottlenecks.stream()
                .collect(Collectors.groupingBy(PrBottleneck::getBottleneckType));

        // Build summary
        PrBottleneckSummaryDto summary = new PrBottleneckSummaryDto();
        summary.setSummary(buildSummary(allBottlenecks));

        // Set bottleneck details
        summary.setQuickFix(buildBottleneckDetail(byType.get("QUICK_FIX"), pullRequestRepository));
        summary.setMergeConflicts(buildBottleneckDetail(byType.get("MERGE_CONFLICTS"), pullRequestRepository));
        summary.setHighChurn(buildBottleneckDetail(byType.get("HIGH_CHURN"), pullRequestRepository));
        summary.setLargeCommits(buildBottleneckDetail(byType.get("LARGE_COMMITS"), pullRequestRepository));
        summary.setWorkTypeImbalance(buildBottleneckDetail(byType.get("WORK_TYPE_IMBALANCE"), pullRequestRepository));
        summary.setHotspots(buildBottleneckDetail(byType.get("HOTSPOTS"), pullRequestRepository));

        return ResponseEntity.ok(summary);
    }

    /**
     * Get drill-down details for specific PR bottleneck.
     * GET /api/v1/development-analyses/{analysisId}/metrics/pr/bottlenecks/{prId}/{bottleneckType}
     *
     * @param analysisId     Development analysis ID
     * @param prId           Pull request ID
     * @param bottleneckType Bottleneck type
     * @return Detailed bottleneck information with affected commits
     */
    @GetMapping("/bottlenecks/{prId}/{bottleneckType}")
    public ResponseEntity<PrBottleneckDrillDownDto> getBottleneckDrillDown(
            @PathVariable UUID analysisId,
            @PathVariable UUID prId,
            @PathVariable String bottleneckType
    ) {
        log.debug("Getting bottleneck drill-down for PR {}, type={}", prId, bottleneckType);

        // Get PR
        PullRequest pr = pullRequestRepository.findById(prId)
                .orElseThrow(() -> new IllegalArgumentException("PR not found: " + prId));

        // Get bottleneck
        PrBottleneck bottleneck = prBottleneckRepository.findByPrIdAndBottleneckType(prId, bottleneckType.toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Bottleneck not found: " + bottleneckType));

        // Get affected commits
        List<AffectedCommitItemDto> affectedCommits = getAffectedCommitItems(
                bottleneck.getAffectedCommitShas(),
                prId
        );

        // Build response
        PrBottleneckDrillDownDto drillDown = new PrBottleneckDrillDownDto();
        drillDown.setPrId(pr.getId().toString());
        drillDown.setPrNumber(pr.getNumber());
        drillDown.setPrTitle(pr.getTitle());
        drillDown.setBottleneckType(bottleneck.getBottleneckType());
        drillDown.setSeverity(bottleneck.getSeverity());
        drillDown.setAffectedCommits(affectedCommits);
        drillDown.setTotalAffectedCommits(bottleneck.getAffectedCommits());
        drillDown.setTotalPrCommits((int) prCommitRepository.countByPrId(prId));
        drillDown.setAffectedPercentage(bottleneck.getAffectedPercentage());

        return ResponseEntity.ok(drillDown);
    }

    /**
     * Get affected commit SHAs for drill-down to CommitsTab.
     * GET /api/v1/development-analyses/{analysisId}/metrics/pr/bottlenecks/{prId}/{bottleneckType}/commit-shas
     *
     * @param analysisId     Development analysis ID
     * @param prId           Pull request ID
     * @param bottleneckType Bottleneck type
     * @return List of affected commit SHAs
     */
    @GetMapping("/bottlenecks/{prId}/{bottleneckType}/commit-shas")
    public ResponseEntity<List<String>> getAffectedCommitShas(
            @PathVariable UUID analysisId,
            @PathVariable UUID prId,
            @PathVariable String bottleneckType
    ) {
        log.debug("Getting affected commit SHAs for PR {}, type={}", prId, bottleneckType);

        PrBottleneck bottleneck = prBottleneckRepository.findByPrIdAndBottleneckType(prId, bottleneckType.toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Bottleneck not found: " + bottleneckType));

        return ResponseEntity.ok(bottleneck.getAffectedCommitShas());
    }

    // Helper methods

    private PrBottleneckSummaryDto.Summary buildSummary(List<PrBottleneck> bottlenecks) {
        // Count unique PRs by bottleneck type
        Map<UUID, Set<String>> prBottlenecks = new HashMap<>();

        for (PrBottleneck b : bottlenecks) {
            prBottlenecks
                    .computeIfAbsent(b.getPrId(), k -> new HashSet<>())
                    .add(b.getBottleneckType());
        }

        PrBottleneckSummaryDto.Summary summary = new PrBottleneckSummaryDto.Summary();

        // Count PRs with each flag/bottleneck
        for (Set<String> types : prBottlenecks.values()) {
            if (types.contains("QUICK_FIX")) summary.setQuickFixCount(summary.getQuickFixCount() + 1);
            if (types.contains("MERGE_CONFLICTS")) summary.setMergeConflictCount(summary.getMergeConflictCount() + 1);
            if (types.contains("HIGH_CHURN")) summary.setHighChurnCount(summary.getHighChurnCount() + 1);
            if (types.contains("LARGE_COMMITS")) summary.setLargeCommitsCount(summary.getLargeCommitsCount() + 1);
            if (types.contains("WORK_TYPE_IMBALANCE")) summary.setWorkTypeImbalanceCount(summary.getWorkTypeImbalanceCount() + 1);
            if (types.contains("HOTSPOTS")) summary.setHotspotPrCount(summary.getHotspotPrCount() + 1);
        }

        summary.setTotalPrs(prBottlenecks.size());

        return summary;
    }

    private PrBottleneckSummaryDto.BottleneckDetail buildBottleneckDetail(
            List<PrBottleneck> bottlenecks,
            PullRequestRepository prRepository
    ) {
        if (CollectionUtils.isEmpty(bottlenecks)) {
            PrBottleneckSummaryDto.BottleneckDetail detail = new PrBottleneckSummaryDto.BottleneckDetail();
            detail.setCount(0);
            detail.setPrIds(Collections.emptyList());
            detail.setPrs(Collections.emptyList());
            return detail;
        }

        List<UUID> prIds = bottlenecks.stream()
                .map(PrBottleneck::getPrId)
                .distinct()
                .collect(Collectors.toList());

        // Load PR details
        List<PrMetricItemDto> prItems = prIds.stream()
                .map(prRepository::findById)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .map(this::toPrMetricItem)
                .collect(Collectors.toList());

        PrBottleneckSummaryDto.BottleneckDetail detail = new PrBottleneckSummaryDto.BottleneckDetail();
        detail.setCount(prIds.size());
        detail.setPrIds(prIds.stream().map(UUID::toString).collect(Collectors.toList()));
        detail.setPrs(prItems);

        return detail;
    }

    private PrMetricItemDto toPrMetricItem(PullRequest pr) {
        PrMetricItemDto item = new PrMetricItemDto();
        item.setPrId(pr.getId().toString());
        item.setPrNumber(pr.getNumber());
        item.setTitle(pr.getTitle());
        item.setAuthor(pr.getAuthor() != null ? pr.getAuthor().name() : null);
        item.setCreatedAt(pr.getCreatedAt());
        item.setMergedAt(pr.getMergedAt());
        item.setState(pr.getState() != null ? pr.getState().name() : null);
        return item;
    }

    private List<AffectedCommitItemDto> getAffectedCommitItems(List<String> commitShas, UUID prId) {
        // Get commit order from PR-Commit relationships
        List<PullRequestCommit> prCommits = prCommitRepository.findByPrIdOrderByOrderIndexAsc(prId);
        Map<String, Integer> commitOrder = new HashMap<>();
        for (int i = 0; i < prCommits.size(); i++) {
            commitOrder.put(prCommits.get(i).getCommitSha(), i);
        }

        // Sort affected commits by order
        return commitShas.stream()
                .sorted(Comparator.comparing(sha -> commitOrder.getOrDefault(sha, Integer.MAX_VALUE)))
                .map(sha -> {
                    AffectedCommitItemDto item = new AffectedCommitItemDto();
                    item.setCommitSha(sha);
                    item.setOrderIndex(commitOrder.getOrDefault(sha, -1));
                    return item;
                })
                .collect(Collectors.toList());
    }

    // DTOs

    public static class PrBottleneckSummaryDto {
        private Summary summary;
        private BottleneckDetail quickFix;
        private BottleneckDetail mergeConflicts;
        private BottleneckDetail highChurn;
        private BottleneckDetail largeCommits;
        private BottleneckDetail workTypeImbalance;
        private BottleneckDetail hotspots;

        // Getters and Setters
        public Summary getSummary() { return summary; }
        public void setSummary(Summary summary) { this.summary = summary; }
        public BottleneckDetail getQuickFix() { return quickFix; }
        public void setQuickFix(BottleneckDetail quickFix) { this.quickFix = quickFix; }
        public BottleneckDetail getMergeConflicts() { return mergeConflicts; }
        public void setMergeConflicts(BottleneckDetail mergeConflicts) { this.mergeConflicts = mergeConflicts; }
        public BottleneckDetail getHighChurn() { return highChurn; }
        public void setHighChurn(BottleneckDetail highChurn) { this.highChurn = highChurn; }
        public BottleneckDetail getLargeCommits() { return largeCommits; }
        public void setLargeCommits(BottleneckDetail largeCommits) { this.largeCommits = largeCommits; }
        public BottleneckDetail getWorkTypeImbalance() { return workTypeImbalance; }
        public void setWorkTypeImbalance(BottleneckDetail workTypeImbalance) { this.workTypeImbalance = workTypeImbalance; }
        public BottleneckDetail getHotspots() { return hotspots; }
        public void setHotspots(BottleneckDetail hotspots) { this.hotspots = hotspots; }

        public static class Summary {
            private int quickFixCount = 0;
            private int mergeConflictCount = 0;
            private int highChurnCount = 0;
            private int largeCommitsCount = 0;
            private int workTypeImbalanceCount = 0;
            private int hotspotPrCount = 0;
            private int totalPrs = 0;

            // Getters and Setters
            public int getQuickFixCount() { return quickFixCount; }
            public void setQuickFixCount(int quickFixCount) { this.quickFixCount = quickFixCount; }
            public int getMergeConflictCount() { return mergeConflictCount; }
            public void setMergeConflictCount(int mergeConflictCount) { this.mergeConflictCount = mergeConflictCount; }
            public int getHighChurnCount() { return highChurnCount; }
            public void setHighChurnCount(int highChurnCount) { this.highChurnCount = highChurnCount; }
            public int getLargeCommitsCount() { return largeCommitsCount; }
            public void setLargeCommitsCount(int largeCommitsCount) { this.largeCommitsCount = largeCommitsCount; }
            public int getWorkTypeImbalanceCount() { return workTypeImbalanceCount; }
            public void setWorkTypeImbalanceCount(int workTypeImbalanceCount) { this.workTypeImbalanceCount = workTypeImbalanceCount; }
            public int getHotspotPrCount() { return hotspotPrCount; }
            public void setHotspotPrCount(int hotspotPrCount) { this.hotspotPrCount = hotspotPrCount; }
            public int getTotalPrs() { return totalPrs; }
            public void setTotalPrs(int totalPrs) { this.totalPrs = totalPrs; }
        }

        public static class BottleneckDetail {
            private int count;
            private List<String> prIds;
            private List<PrMetricItemDto> prs;
            private Double averageValue;
            private Double threshold;

            // Getters and Setters
            public int getCount() { return count; }
            public void setCount(int count) { this.count = count; }
            public List<String> getPrIds() { return prIds; }
            public void setPrIds(List<String> prIds) { this.prIds = prIds; }
            public List<PrMetricItemDto> getPrs() { return prs; }
            public void setPrs(List<PrMetricItemDto> prs) { this.prs = prs; }
            public Double getAverageValue() { return averageValue; }
            public void setAverageValue(Double averageValue) { this.averageValue = averageValue; }
            public Double getThreshold() { return threshold; }
            public void setThreshold(Double threshold) { this.threshold = threshold; }
        }
    }

    public static class PrBottleneckDrillDownDto {
        private String prId;
        private Integer prNumber;
        private String prTitle;
        private String bottleneckType;
        private String severity;
        private List<AffectedCommitItemDto> affectedCommits;
        private int totalAffectedCommits;
        private int totalPrCommits;
        private double affectedPercentage;

        // Getters and Setters
        public String getPrId() { return prId; }
        public void setPrId(String prId) { this.prId = prId; }
        public Integer getPrNumber() { return prNumber; }
        public void setPrNumber(Integer prNumber) { this.prNumber = prNumber; }
        public String getPrTitle() { return prTitle; }
        public void setPrTitle(String prTitle) { this.prTitle = prTitle; }
        public String getBottleneckType() { return bottleneckType; }
        public void setBottleneckType(String bottleneckType) { this.bottleneckType = bottleneckType; }
        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }
        public List<AffectedCommitItemDto> getAffectedCommits() { return affectedCommits; }
        public void setAffectedCommits(List<AffectedCommitItemDto> affectedCommits) { this.affectedCommits = affectedCommits; }
        public int getTotalAffectedCommits() { return totalAffectedCommits; }
        public void setTotalAffectedCommits(int totalAffectedCommits) { this.totalAffectedCommits = totalAffectedCommits; }
        public int getTotalPrCommits() { return totalPrCommits; }
        public void setTotalPrCommits(int totalPrCommits) { this.totalPrCommits = totalPrCommits; }
        public double getAffectedPercentage() { return affectedPercentage; }
        public void setAffectedPercentage(double affectedPercentage) { this.affectedPercentage = affectedPercentage; }
    }

    public static class PrMetricItemDto {
        private String prId;
        private Integer prNumber;
        private String title;
        private String author;
        private Instant createdAt;
        private Instant mergedAt;
        private String state;

        // Getters and Setters
        public String getPrId() { return prId; }
        public void setPrId(String prId) { this.prId = prId; }
        public Integer getPrNumber() { return prNumber; }
        public void setPrNumber(Integer prNumber) { this.prNumber = prNumber; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getAuthor() { return author; }
        public void setAuthor(String author) { this.author = author; }
        public Instant getCreatedAt() { return createdAt; }
        public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
        public Instant getMergedAt() { return mergedAt; }
        public void setMergedAt(Instant mergedAt) { this.mergedAt = mergedAt; }
        public String getState() { return state; }
        public void setState(String state) { this.state = state; }
    }

    public static class AffectedCommitItemDto {
        private String commitSha;
        private int orderIndex;

        // Getters and Setters
        public String getCommitSha() { return commitSha; }
        public void setCommitSha(String commitSha) { this.commitSha = commitSha; }
        public int getOrderIndex() { return orderIndex; }
        public void setOrderIndex(int orderIndex) { this.orderIndex = orderIndex; }
    }
}
