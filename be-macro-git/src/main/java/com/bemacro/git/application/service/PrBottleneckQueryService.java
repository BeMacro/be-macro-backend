package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.PrBottleneckRepository;
import com.bemacro.git.application.port.output.PullRequestCommitRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.bottleneck.dto.PrAffectedCommitItemDto;
import com.bemacro.git.application.service.bottleneck.dto.PrMetricItemDto;
import com.bemacro.git.domain.entity.PrBottleneck;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestCommit;
import com.bemacro.git.presentation.dto.PrBottleneckDrillDownDto;
import com.bemacro.git.presentation.dto.PrBottleneckSummaryDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Application service for querying PR bottleneck summary and drill-down.
 * Belongs to the git/development-analysis bounded context.
 * Not exposed via REST; PR bottleneck data is served from standard bottleneck detection results (BottleneckMetricsController / core detection API).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PrBottleneckQueryService {

    private static final int DEFAULT_DAYS = 30;

    private final PrBottleneckRepository prBottleneckRepository;
    private final PullRequestRepository pullRequestRepository;
    private final PullRequestCommitRepository prCommitRepository;

    public PrBottleneckSummaryDto getPrBottlenecks(UUID analysisId, Instant startDate, Instant endDate) {
        if (startDate == null) {
            startDate = Instant.now().minus(java.time.Duration.ofDays(DEFAULT_DAYS));
        }
        if (endDate == null) {
            endDate = Instant.now();
        }

        List<PrBottleneck> allBottlenecks = prBottleneckRepository.findByAnalysisIdAndDateRange(
                analysisId, startDate, endDate);
        Map<String, List<PrBottleneck>> byType = allBottlenecks.stream()
                .collect(Collectors.groupingBy(PrBottleneck::getBottleneckType));

        PrBottleneckSummaryDto summary = new PrBottleneckSummaryDto();
        summary.setSummary(buildSummary(allBottlenecks));
        summary.setQuickFix(buildBottleneckDetail(byType.get("QUICK_FIX")));
        summary.setMergeConflicts(buildBottleneckDetail(byType.get("MERGE_CONFLICTS")));
        summary.setHighChurn(buildBottleneckDetail(byType.get("HIGH_CHURN")));
        summary.setLargeCommits(buildBottleneckDetail(byType.get("LARGE_COMMITS")));
        summary.setWorkTypeImbalance(buildBottleneckDetail(byType.get("WORK_TYPE_IMBALANCE")));
        summary.setHotspots(buildBottleneckDetail(byType.get("HOTSPOTS")));
        return summary;
    }

    public PrBottleneckDrillDownDto getBottleneckDrillDown(UUID analysisId, UUID prId, String bottleneckType) {
        PullRequest pr = pullRequestRepository.findById(prId)
                .orElseThrow(() -> new IllegalArgumentException("PR not found: " + prId));
        PrBottleneck bottleneck = prBottleneckRepository.findByPrIdAndBottleneckType(prId, bottleneckType.toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Bottleneck not found: " + bottleneckType));

        List<PrAffectedCommitItemDto> affectedCommits = getAffectedCommitItems(bottleneck.getAffectedCommitShas(), prId);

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
        return drillDown;
    }

    public List<String> getAffectedCommitShas(UUID prId, String bottleneckType) {
        PrBottleneck bottleneck = prBottleneckRepository.findByPrIdAndBottleneckType(prId, bottleneckType.toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Bottleneck not found: " + bottleneckType));
        return bottleneck.getAffectedCommitShas();
    }

    private PrBottleneckSummaryDto.Summary buildSummary(List<PrBottleneck> bottlenecks) {
        Map<UUID, Set<String>> prBottlenecks = new HashMap<>();
        for (PrBottleneck b : bottlenecks) {
            prBottlenecks.computeIfAbsent(b.getPrId(), k -> new HashSet<>()).add(b.getBottleneckType());
        }

        PrBottleneckSummaryDto.Summary summary = new PrBottleneckSummaryDto.Summary();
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

    private PrBottleneckSummaryDto.BottleneckDetail buildBottleneckDetail(List<PrBottleneck> bottlenecks) {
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

        List<PrMetricItemDto> prItems = prIds.stream()
                .map(pullRequestRepository::findById)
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

    private List<PrAffectedCommitItemDto> getAffectedCommitItems(List<String> commitShas, UUID prId) {
        List<PullRequestCommit> prCommits = prCommitRepository.findByPrIdOrderByOrderIndexAsc(prId);
        Map<String, Integer> commitOrder = new HashMap<>();
        for (int i = 0; i < prCommits.size(); i++) {
            commitOrder.put(prCommits.get(i).getCommitSha(), i);
        }
        return commitShas.stream()
                .sorted(Comparator.comparing(sha -> commitOrder.getOrDefault(sha, Integer.MAX_VALUE)))
                .map(sha -> {
                    PrAffectedCommitItemDto item = new PrAffectedCommitItemDto();
                    item.setCommitSha(sha);
                    item.setOrderIndex(commitOrder.getOrDefault(sha, -1));
                    return item;
                })
                .collect(Collectors.toList());
    }
}
