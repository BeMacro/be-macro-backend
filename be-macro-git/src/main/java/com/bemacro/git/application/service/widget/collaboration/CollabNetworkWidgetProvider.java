package com.bemacro.git.application.service.widget.collaboration;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.collaboration.dto.CollabNetworkData;
import com.bemacro.git.application.service.widget.collaboration.dto.CollabNetworkData.NetworkEdge;
import com.bemacro.git.application.service.widget.collaboration.dto.CollabNetworkData.NetworkNode;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.design.WidgetStyleFactory;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Provider for Collaboration Network widget.
 * Shows network of author-reviewer relationships.
 */
@Slf4j
@Component
public class CollabNetworkWidgetProvider extends AbstractGitWidgetProvider<CollabNetworkData> {

    private static final double SILO_RISK_THRESHOLD = 0.3;

    public CollabNetworkWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.COLLAB_NETWORK_SUMMARY;
    }

    @Override
    public CollabNetworkData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return CollabNetworkData.builder()
                        .nodes(List.of())
                        .edges(List.of())
                        .totalCollaborations(0)
                        .uniqueContributors(0)
                        .networkDensity(0)
                        .hasSiloRisk(true)
                        .build();
            }

            // Build contributor stats
            Map<String, ContributorStats> contributorStats = new HashMap<>();
            // Build edge map: "author:reviewer" -> count
            Map<String, Integer> edgeMap = new HashMap<>();

            for (PullRequest pr : allPrs) {
                if (pr.getAuthor() == null) continue;

                String authorEmail = pr.getAuthor().email().toLowerCase();
                String authorName = pr.getAuthor().name();

                // Update author stats
                ContributorStats authorStats = contributorStats.computeIfAbsent(authorEmail,
                        e -> new ContributorStats(authorName, e));
                authorStats.prCount++;

                for (PullRequestReview review : pr.getReviews()) {
                    if (review.getReviewer() == null) continue;

                    String reviewerEmail = review.getReviewer().email().toLowerCase();
                    String reviewerName = review.getReviewer().name();

                    // Skip self-reviews
                    if (authorEmail.equals(reviewerEmail)) continue;

                    // Update reviewer stats
                    ContributorStats reviewerStats = contributorStats.computeIfAbsent(reviewerEmail,
                            e -> new ContributorStats(reviewerName, e));
                    reviewerStats.reviewCount++;

                    // Track connections
                    authorStats.connections.add(reviewerEmail);
                    reviewerStats.connections.add(authorEmail);

                    // Update edge count
                    String edgeKey = authorEmail + ":" + reviewerEmail;
                    edgeMap.merge(edgeKey, 1, Integer::sum);
                }
            }

            // Build nodes
            List<NetworkNode> nodes = contributorStats.values().stream()
                    .map(stats -> NetworkNode.builder()
                            .id(stats.email)
                            .name(stats.name != null ? stats.name : stats.email)
                            .email(stats.email)
                            .prCount(stats.prCount)
                            .reviewCount(stats.reviewCount)
                            .connectionCount(stats.connections.size())
                            .build())
                    .toList();

            // Build edges
            Set<String> processedEdges = new HashSet<>();
            List<NetworkEdge> edges = new ArrayList<>();
            int totalCollaborations = 0;

            for (Map.Entry<String, Integer> entry : edgeMap.entrySet()) {
                String[] parts = entry.getKey().split(":");
                String source = parts[0];
                String target = parts[1];
                int weight = entry.getValue();
                totalCollaborations += weight;

                // Check for reverse edge
                String reverseKey = target + ":" + source;
                boolean isBidirectional = edgeMap.containsKey(reverseKey);

                // Create canonical edge key
                String canonicalKey = source.compareTo(target) < 0
                        ? source + ":" + target
                        : target + ":" + source;

                if (!processedEdges.contains(canonicalKey)) {
                    processedEdges.add(canonicalKey);

                    // Combine weights if bidirectional
                    int combinedWeight = weight;
                    if (isBidirectional) {
                        combinedWeight += edgeMap.getOrDefault(reverseKey, 0);
                    }

                    edges.add(NetworkEdge.builder()
                            .source(source)
                            .target(target)
                            .weight(combinedWeight)
                            .isBidirectional(isBidirectional)
                            .build());
                }
            }

            // Calculate network density
            int n = nodes.size();
            int maxPossibleEdges = n * (n - 1); // Directed graph
            double density = maxPossibleEdges > 0
                    ? (double) edgeMap.size() / maxPossibleEdges
                    : 0;

            // Find most active pair
            String mostActivePair = "";
            int mostActivePairCount = 0;
            for (NetworkEdge edge : edges) {
                if (edge.getWeight() > mostActivePairCount) {
                    mostActivePairCount = edge.getWeight();
                    mostActivePair = edge.getSource() + " ↔ " + edge.getTarget();
                }
            }

            // Count isolated contributors (no connections)
            int isolatedCount = (int) nodes.stream()
                    .filter(node -> node.getConnectionCount() == 0)
                    .count();

            return CollabNetworkData.builder()
                    .nodes(nodes)
                    .edges(edges)
                    .totalCollaborations(totalCollaborations)
                    .uniqueContributors(nodes.size())
                    .networkDensity(roundToTwoDecimals(density))
                    .mostActivePair(mostActivePair)
                    .mostActivePairCount(mostActivePairCount)
                    .isolatedCount(isolatedCount)
                    .hasSiloRisk(density < SILO_RISK_THRESHOLD)
                    .build();
        } catch (Exception e) {
            log.error("Error building Collaboration Network widget for analysis {}", request.getAnalysisId(), e);
            return CollabNetworkData.builder()
                    .nodes(List.of())
                    .edges(List.of())
                    .totalCollaborations(0)
                    .uniqueContributors(0)
                    .networkDensity(0)
                    .hasSiloRisk(true)
                    .build();
        }
    }

    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100) / 100.0;
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.COLLAB_NETWORK_SUMMARY.getTitle())
                .description(GitWidgetType.COLLAB_NETWORK_SUMMARY.getDescription())
                .visualizationType("NETWORK_GRAPH")
                .styleConfig(WidgetStyleFactory.collaborationNetworkStyle())
                .build();
    }

    /**
     * Helper class to track contributor statistics during processing.
     */
    private static class ContributorStats {
        String name;
        String email;
        int prCount = 0;
        int reviewCount = 0;
        Set<String> connections = new HashSet<>();

        ContributorStats(String name, String email) {
            this.name = name;
            this.email = email;
        }
    }
}
