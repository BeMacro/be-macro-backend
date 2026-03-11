package com.bemacro.git.application.service.widget.collaboration.dto;

import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data for the Knowledge Distribution widget.
 * Shows bus factor and contributor distribution across the codebase.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CollabKnowledgeDistributionData implements WidgetData {

    // Overall knowledge distribution score (0-100)
    private int overallScore;

    // Bus factor metrics
    private double avgContributorsPerFile;    // Average contributors per touched file
    private int filesWithSingleContributor;   // Knowledge islands
    private int filesWithMultipleContributors;

    // Contributor concentration
    private double topContributorPercentage;  // % of work by top contributor
    private double top3ContributorsPercentage; // % of work by top 3

    // Risk counts
    private int knowledgeIslandCount;   // Files with >80% single owner
    private int lowOwnershipCount;      // Files with no clear owner
    private int totalFilesTouched;      // Total unique files in period

    // Risk files (top 5)
    private List<RiskFile> riskFiles;

    // Health status
    private String healthStatus; // GOOD, WARNING, CRITICAL

    // Benchmark
    private double benchmarkAvgContributors; // Good: > 2.0

    /**
     * A file at risk due to knowledge concentration.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiskFile {
        private String filePath;
        private String riskType;           // KNOWLEDGE_ISLAND, LOW_OWNERSHIP
        private String primaryOwner;       // Main contributor
        private double ownershipPercent;   // How much they own
        private int totalContributors;     // Number of contributors
    }
}
