package com.bemacro.git.application.service.widget.collaboration.dto;

import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data for the Collaboration Network widget.
 * Shows network of author-reviewer relationships.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CollabNetworkData implements WidgetData {

    // Network nodes (contributors)
    private List<NetworkNode> nodes;

    // Network edges (collaboration links)
    private List<NetworkEdge> edges;

    // Summary stats
    private int totalCollaborations;
    private int uniqueContributors;
    private double networkDensity; // 0-1, higher = more connected

    // Most active pair
    private String mostActivePair;
    private int mostActivePairCount;

    // Isolated contributors (no collaborations)
    private int isolatedCount;

    // Health indicator
    private boolean hasSiloRisk; // true if density < 0.3

    /**
     * A node in the collaboration network (a contributor).
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NetworkNode {
        private String id;       // Email as unique ID
        private String name;
        private String email;
        private int prCount;     // PRs authored
        private int reviewCount; // Reviews given
        private int connectionCount; // Number of unique collaborators
    }

    /**
     * An edge in the collaboration network (a collaboration).
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NetworkEdge {
        private String source;   // Author email
        private String target;   // Reviewer email
        private int weight;      // Number of reviews
        private boolean isBidirectional; // Both directions exist
    }
}
