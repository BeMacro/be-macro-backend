package com.bemacro.git.application.service.widget.collaboration;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.collaboration.dto.CollabKnowledgeDistributionData;
import com.bemacro.git.application.service.widget.collaboration.dto.CollabKnowledgeDistributionData.RiskFile;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.design.WidgetStyleFactory;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Provider for Knowledge Distribution widget.
 * Shows bus factor and contributor distribution across the codebase.
 */
@Slf4j
@Component
public class CollabKnowledgeDistributionWidgetProvider extends AbstractGitWidgetProvider<CollabKnowledgeDistributionData> {

    private static final double KNOWLEDGE_ISLAND_THRESHOLD = 80.0;  // >80% = knowledge island
    private static final double LOW_OWNERSHIP_THRESHOLD = 30.0;     // <30% max = low ownership
    private static final double BENCHMARK_AVG_CONTRIBUTORS = 2.0;
    private static final int MAX_RISK_FILES = 5;

    public CollabKnowledgeDistributionWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.COLLAB_KNOWLEDGE_DISTRIBUTION;
    }

    @Override
    public CollabKnowledgeDistributionData getData(WidgetRequest request) {
        try {
            List<Commit> commits = fetchCommits(request);

            if (commits.isEmpty()) {
                return CollabKnowledgeDistributionData.builder()
                        .overallScore(0)
                        .healthStatus("UNKNOWN")
                        .riskFiles(List.of())
                        .benchmarkAvgContributors(BENCHMARK_AVG_CONTRIBUTORS)
                        .build();
            }

            // Build file -> contributor -> commit count map
            Map<String, Map<String, Integer>> fileContributors = new HashMap<>();
            Map<String, Integer> contributorTotalCommits = new HashMap<>();

            for (Commit commit : commits) {
                if (commit.getAuthor() == null) continue;

                String authorEmail = commit.getAuthor().email().toLowerCase();
                contributorTotalCommits.merge(authorEmail, 1, Integer::sum);

                // Get files from commit (using filesChanged if available)
                List<String> files = getFilesFromCommit(commit);
                for (String file : files) {
                    fileContributors
                            .computeIfAbsent(file, k -> new HashMap<>())
                            .merge(authorEmail, 1, Integer::sum);
                }
            }

            // If no file data available, calculate based on contributors only
            if (fileContributors.isEmpty()) {
                return buildContributorOnlyData(contributorTotalCommits);
            }

            // Calculate metrics
            int totalFiles = fileContributors.size();
            int singleContributorFiles = 0;
            int multiContributorFiles = 0;
            int knowledgeIslandCount = 0;
            int lowOwnershipCount = 0;
            List<RiskFile> riskFiles = new ArrayList<>();

            double totalContributorsPerFile = 0;

            for (Map.Entry<String, Map<String, Integer>> entry : fileContributors.entrySet()) {
                String filePath = entry.getKey();
                Map<String, Integer> contributors = entry.getValue();
                int contributorCount = contributors.size();

                totalContributorsPerFile += contributorCount;

                if (contributorCount == 1) {
                    singleContributorFiles++;
                } else {
                    multiContributorFiles++;
                }

                // Calculate ownership percentages
                int totalCommitsToFile = contributors.values().stream().mapToInt(Integer::intValue).sum();
                String topContributor = null;
                int topContributorCommits = 0;

                for (Map.Entry<String, Integer> contrib : contributors.entrySet()) {
                    if (contrib.getValue() > topContributorCommits) {
                        topContributorCommits = contrib.getValue();
                        topContributor = contrib.getKey();
                    }
                }

                double topOwnership = totalCommitsToFile > 0
                        ? (topContributorCommits * 100.0) / totalCommitsToFile
                        : 0;

                // Check for knowledge island (single contributor owns >80%)
                if (topOwnership >= KNOWLEDGE_ISLAND_THRESHOLD) {
                    knowledgeIslandCount++;
                    if (riskFiles.size() < MAX_RISK_FILES) {
                        riskFiles.add(RiskFile.builder()
                                .filePath(truncateFilePath(filePath))
                                .riskType("KNOWLEDGE_ISLAND")
                                .primaryOwner(topContributor)
                                .ownershipPercent(roundToOneDecimal(topOwnership))
                                .totalContributors(contributorCount)
                                .build());
                    }
                }
                // Check for low ownership (no one owns >30%)
                else if (topOwnership < LOW_OWNERSHIP_THRESHOLD && contributorCount > 2) {
                    lowOwnershipCount++;
                    if (riskFiles.size() < MAX_RISK_FILES) {
                        riskFiles.add(RiskFile.builder()
                                .filePath(truncateFilePath(filePath))
                                .riskType("LOW_OWNERSHIP")
                                .primaryOwner(topContributor)
                                .ownershipPercent(roundToOneDecimal(topOwnership))
                                .totalContributors(contributorCount)
                                .build());
                    }
                }
            }

            double avgContributorsPerFile = totalFiles > 0
                    ? totalContributorsPerFile / totalFiles
                    : 0;

            // Calculate contributor concentration
            int totalCommits = commits.size();
            List<Integer> sortedCommitCounts = contributorTotalCommits.values().stream()
                    .sorted(Comparator.reverseOrder())
                    .toList();

            double topContributorPct = !sortedCommitCounts.isEmpty()
                    ? (sortedCommitCounts.get(0) * 100.0) / totalCommits
                    : 0;

            double top3Pct = sortedCommitCounts.stream()
                    .limit(3)
                    .mapToInt(Integer::intValue)
                    .sum() * 100.0 / totalCommits;

            // Calculate overall score
            int score = calculateScore(avgContributorsPerFile, knowledgeIslandCount, lowOwnershipCount, totalFiles);
            String healthStatus = determineHealthStatus(score);

            return CollabKnowledgeDistributionData.builder()
                    .overallScore(score)
                    .avgContributorsPerFile(roundToOneDecimal(avgContributorsPerFile))
                    .filesWithSingleContributor(singleContributorFiles)
                    .filesWithMultipleContributors(multiContributorFiles)
                    .topContributorPercentage(roundToOneDecimal(topContributorPct))
                    .top3ContributorsPercentage(roundToOneDecimal(top3Pct))
                    .knowledgeIslandCount(knowledgeIslandCount)
                    .lowOwnershipCount(lowOwnershipCount)
                    .totalFilesTouched(totalFiles)
                    .riskFiles(riskFiles)
                    .healthStatus(healthStatus)
                    .benchmarkAvgContributors(BENCHMARK_AVG_CONTRIBUTORS)
                    .build();
        } catch (Exception e) {
            log.error("Error building Knowledge Distribution widget for analysis {}", request.getAnalysisId(), e);
            return CollabKnowledgeDistributionData.builder()
                    .overallScore(0)
                    .healthStatus("UNKNOWN")
                    .riskFiles(List.of())
                    .benchmarkAvgContributors(BENCHMARK_AVG_CONTRIBUTORS)
                    .build();
        }
    }

    private List<String> getFilesFromCommit(Commit commit) {
        // If commit has file change data, extract file paths
        // For now, return empty list if no file data available
        // This can be enhanced when file change data is available
        return List.of();
    }

    private CollabKnowledgeDistributionData buildContributorOnlyData(Map<String, Integer> contributorTotalCommits) {
        // Fallback when no file data: calculate based on contributor distribution only
        int totalCommits = contributorTotalCommits.values().stream().mapToInt(Integer::intValue).sum();
        int uniqueContributors = contributorTotalCommits.size();

        List<Integer> sortedCommitCounts = contributorTotalCommits.values().stream()
                .sorted(Comparator.reverseOrder())
                .toList();

        double topContributorPct = !sortedCommitCounts.isEmpty()
                ? (sortedCommitCounts.get(0) * 100.0) / totalCommits
                : 0;

        double top3Pct = sortedCommitCounts.stream()
                .limit(3)
                .mapToInt(Integer::intValue)
                .sum() * 100.0 / totalCommits;

        // Score based on contributor diversity
        int score = 50; // Base score
        if (uniqueContributors >= 5) score += 20;
        else if (uniqueContributors >= 3) score += 10;
        if (topContributorPct < 50) score += 15;
        if (top3Pct < 80) score += 15;

        score = Math.min(100, Math.max(0, score));

        return CollabKnowledgeDistributionData.builder()
                .overallScore(score)
                .avgContributorsPerFile(0)
                .filesWithSingleContributor(0)
                .filesWithMultipleContributors(0)
                .topContributorPercentage(roundToOneDecimal(topContributorPct))
                .top3ContributorsPercentage(roundToOneDecimal(top3Pct))
                .knowledgeIslandCount(0)
                .lowOwnershipCount(0)
                .totalFilesTouched(0)
                .riskFiles(List.of())
                .healthStatus(determineHealthStatus(score))
                .benchmarkAvgContributors(BENCHMARK_AVG_CONTRIBUTORS)
                .build();
    }

    private int calculateScore(double avgContributors, int knowledgeIslands, int lowOwnership, int totalFiles) {
        int score = 100;

        // Penalize for low average contributors
        if (avgContributors < BENCHMARK_AVG_CONTRIBUTORS) {
            score -= (int) ((BENCHMARK_AVG_CONTRIBUTORS - avgContributors) * 20);
        }

        // Penalize for knowledge islands (5 points each)
        score -= knowledgeIslands * 5;

        // Penalize for low ownership files (3 points each)
        score -= lowOwnership * 3;

        return Math.max(0, Math.min(100, score));
    }

    private String determineHealthStatus(int score) {
        if (score >= 70) return "GOOD";
        if (score >= 50) return "WARNING";
        return "CRITICAL";
    }

    private String truncateFilePath(String path) {
        if (path == null) return "";
        if (path.length() <= 50) return path;
        return "..." + path.substring(path.length() - 47);
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.COLLAB_KNOWLEDGE_DISTRIBUTION.getTitle())
                .description(GitWidgetType.COLLAB_KNOWLEDGE_DISTRIBUTION.getDescription())
                .visualizationType("GAUGE_WITH_LIST")
                .styleConfig(WidgetStyleFactory.knowledgeDistributionStyle())
                .build();
    }
}
