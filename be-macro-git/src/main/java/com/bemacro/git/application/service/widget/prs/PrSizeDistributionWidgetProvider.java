package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.PrSizeDistributionData;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.widget.design.WidgetStyleFactory;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Provider for PR Size Distribution widget.
 * Shows distribution of PRs by size category (Small, Medium, Large, XLarge).
 */
@Slf4j
@Component
public class PrSizeDistributionWidgetProvider extends AbstractGitWidgetProvider<PrSizeDistributionData> {

    private static final double BENCHMARK_OVERSIZED_THRESHOLD = 25.0; // Industry: < 25% oversized is healthy

    public PrSizeDistributionWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.PR_SIZE_DISTRIBUTION;
    }

    @Override
    public PrSizeDistributionData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return PrSizeDistributionData.builder()
                        .totalPrCount(0)
                        .healthStatus("UNKNOWN")
                        .benchmarkOversizedThreshold(BENCHMARK_OVERSIZED_THRESHOLD)
                        .build();
            }

            // Group PRs by size category
            Map<PrSizeCategory, Long> sizeCounts = allPrs.stream()
                    .collect(Collectors.groupingBy(
                            this::getSizeCategory,
                            Collectors.counting()
                    ));

            int totalPrs = allPrs.size();
            int smallCount = sizeCounts.getOrDefault(PrSizeCategory.SMALL, 0L).intValue();
            int mediumCount = sizeCounts.getOrDefault(PrSizeCategory.MEDIUM, 0L).intValue();
            int largeCount = sizeCounts.getOrDefault(PrSizeCategory.LARGE, 0L).intValue();
            int xlargeCount = sizeCounts.getOrDefault(PrSizeCategory.XLARGE, 0L).intValue();

            // Calculate percentages
            double smallPercentage = calculatePercentage(smallCount, totalPrs);
            double mediumPercentage = calculatePercentage(mediumCount, totalPrs);
            double largePercentage = calculatePercentage(largeCount, totalPrs);
            double xlargePercentage = calculatePercentage(xlargeCount, totalPrs);
            double oversizedPercentage = largePercentage + xlargePercentage;

            // Determine health status
            String healthStatus = determineHealthStatus(oversizedPercentage);

            return PrSizeDistributionData.builder()
                    .totalPrCount(totalPrs)
                    .smallCount(smallCount)
                    .mediumCount(mediumCount)
                    .largeCount(largeCount)
                    .xlargeCount(xlargeCount)
                    .smallPercentage(roundToOneDecimal(smallPercentage))
                    .mediumPercentage(roundToOneDecimal(mediumPercentage))
                    .largePercentage(roundToOneDecimal(largePercentage))
                    .xlargePercentage(roundToOneDecimal(xlargePercentage))
                    .oversizedPercentage(roundToOneDecimal(oversizedPercentage))
                    .trend(TrendDirection.STABLE)
                    .healthStatus(healthStatus)
                    .benchmarkOversizedThreshold(BENCHMARK_OVERSIZED_THRESHOLD)
                    .build();
        } catch (Exception e) {
            log.error("Error building PR Size Distribution widget for analysis {}", request.getAnalysisId(), e);
            return PrSizeDistributionData.builder()
                    .totalPrCount(0)
                    .healthStatus("UNKNOWN")
                    .benchmarkOversizedThreshold(BENCHMARK_OVERSIZED_THRESHOLD)
                    .build();
        }
    }

    private PrSizeCategory getSizeCategory(PullRequest pr) {
        if (pr.hasComputedMetrics() && pr.getComputedMetrics().sizeCategory() != null) {
            return pr.getComputedMetrics().sizeCategory();
        }
        // Fallback: calculate from additions + deletions if metrics not available
        int totalLines = 0;
        if (pr.getComputedMetrics() != null) {
            totalLines = pr.getComputedMetrics().totalLinesChanged();
        }
        return PrSizeCategory.fromLines(totalLines);
    }

    private double calculatePercentage(int count, int total) {
        if (total == 0) return 0.0;
        return (count * 100.0) / total;
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private String determineHealthStatus(double oversizedPercentage) {
        // Good: < 25% oversized PRs
        if (oversizedPercentage < BENCHMARK_OVERSIZED_THRESHOLD) {
            return "GOOD";
        }
        // Warning: 25-50% oversized PRs
        if (oversizedPercentage < 50) {
            return "WARNING";
        }
        // Critical: > 50% oversized PRs
        return "CRITICAL";
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);

        return buildPrDetailTable(prs, request, List.of(
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("state", "State"), col("sizeCategory", "Size"),
                col("linesChanged", "Lines Changed"), col("filesChanged", "Files")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put("sizeCategory", getSizeCategory(pr).name());
            row.put("linesChanged", pr.hasComputedMetrics() ? pr.getComputedMetrics().totalLinesChanged() : 0);
            row.put("filesChanged", pr.hasComputedMetrics() ? pr.getComputedMetrics().filesChanged() : 0);
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.PR_SIZE_DISTRIBUTION.getTitle())
                .description(GitWidgetType.PR_SIZE_DISTRIBUTION.getDescription())
                .visualizationType("DONUT_CHART")
                .styleConfig(WidgetStyleFactory.prSizeDistributionStyle())
                .build();
    }
}
