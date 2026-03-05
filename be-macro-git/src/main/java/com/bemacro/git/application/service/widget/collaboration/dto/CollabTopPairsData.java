package com.bemacro.git.application.service.widget.collaboration.dto;

import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data for the Top Collaborators widget.
 * Shows most active collaboration pairs based on review interactions.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CollabTopPairsData implements WidgetData {

    // Top collaboration pairs (sorted by collaboration score)
    private List<CollaborationPair> collaborationPairs;

    // Summary stats
    private int totalUniquePairs;
    private int totalCollaborations; // Total review interactions
    private double mutualCollaborationRate; // % of pairs that are mutual

    /**
     * A collaboration pair between two contributors.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CollaborationPair {
        private String person1Name;
        private String person1Email;
        private String person2Name;
        private String person2Email;

        // Interaction counts
        private int person1ReviewsPerson2; // P1 reviews P2's PRs
        private int person2ReviewsPerson1; // P2 reviews P1's PRs
        private int totalPrCount;          // Total interactions

        // Collaboration type
        private boolean isMutual; // Both directions exist
        private int collaborationScore; // Mutual: 3x, One-way: 1x per PR
    }
}
