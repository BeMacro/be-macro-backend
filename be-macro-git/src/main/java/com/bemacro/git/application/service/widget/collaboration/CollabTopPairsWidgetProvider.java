package com.bemacro.git.application.service.widget.collaboration;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.collaboration.dto.CollabTopPairsData;
import com.bemacro.git.application.service.widget.collaboration.dto.CollabTopPairsData.CollaborationPair;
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
import java.util.stream.Collectors;

/**
 * Provider for Top Collaborators widget.
 * Shows most active collaboration pairs based on review interactions.
 */
@Slf4j
@Component
public class CollabTopPairsWidgetProvider extends AbstractGitWidgetProvider<CollabTopPairsData> {

    private static final int MAX_PAIRS_DISPLAYED = 10;
    private static final int MUTUAL_SCORE_MULTIPLIER = 3;

    public CollabTopPairsWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.COLLAB_TOP_PAIRS;
    }

    @Override
    public CollabTopPairsData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return CollabTopPairsData.builder()
                        .collaborationPairs(List.of())
                        .totalUniquePairs(0)
                        .totalCollaborations(0)
                        .mutualCollaborationRate(0)
                        .build();
            }

            // Build collaboration map: (authorEmail, reviewerEmail) -> count
            Map<String, Map<String, Integer>> collaborationMap = new HashMap<>();
            Map<String, String> emailToName = new HashMap<>();

            for (PullRequest pr : allPrs) {
                if (pr.getAuthor() == null) continue;

                String authorEmail = pr.getAuthor().email().toLowerCase();
                String authorName = pr.getAuthor().name();
                emailToName.put(authorEmail, authorName);

                for (PullRequestReview review : pr.getReviews()) {
                    if (review.getReviewer() == null) continue;

                    String reviewerEmail = review.getReviewer().email().toLowerCase();
                    String reviewerName = review.getReviewer().name();
                    emailToName.put(reviewerEmail, reviewerName);

                    // Skip self-reviews
                    if (authorEmail.equals(reviewerEmail)) continue;

                    // Record: reviewer reviews author's PR
                    collaborationMap
                            .computeIfAbsent(reviewerEmail, k -> new HashMap<>())
                            .merge(authorEmail, 1, Integer::sum);
                }
            }

            // Build collaboration pairs
            Set<String> processedPairs = new HashSet<>();
            List<CollaborationPair> pairs = new ArrayList<>();

            for (Map.Entry<String, Map<String, Integer>> entry : collaborationMap.entrySet()) {
                String person1Email = entry.getKey();
                for (Map.Entry<String, Integer> inner : entry.getValue().entrySet()) {
                    String person2Email = inner.getKey();

                    // Create canonical pair key to avoid duplicates
                    String pairKey = person1Email.compareTo(person2Email) < 0
                            ? person1Email + ":" + person2Email
                            : person2Email + ":" + person1Email;

                    if (processedPairs.contains(pairKey)) continue;
                    processedPairs.add(pairKey);

                    // Get counts in both directions
                    int p1ReviewsP2 = collaborationMap
                            .getOrDefault(person1Email, Map.of())
                            .getOrDefault(person2Email, 0);
                    int p2ReviewsP1 = collaborationMap
                            .getOrDefault(person2Email, Map.of())
                            .getOrDefault(person1Email, 0);

                    int totalPrs = p1ReviewsP2 + p2ReviewsP1;
                    boolean isMutual = p1ReviewsP2 > 0 && p2ReviewsP1 > 0;
                    int score = isMutual ? totalPrs * MUTUAL_SCORE_MULTIPLIER : totalPrs;

                    pairs.add(CollaborationPair.builder()
                            .person1Name(emailToName.getOrDefault(person1Email, person1Email))
                            .person1Email(person1Email)
                            .person2Name(emailToName.getOrDefault(person2Email, person2Email))
                            .person2Email(person2Email)
                            .person1ReviewsPerson2(p1ReviewsP2)
                            .person2ReviewsPerson1(p2ReviewsP1)
                            .totalPrCount(totalPrs)
                            .isMutual(isMutual)
                            .collaborationScore(score)
                            .build());
                }
            }

            // Sort by collaboration score (descending)
            pairs.sort(Comparator.comparingInt(CollaborationPair::getCollaborationScore).reversed());

            // Calculate summary stats
            int totalCollaborations = pairs.stream()
                    .mapToInt(CollaborationPair::getTotalPrCount)
                    .sum();

            long mutualPairs = pairs.stream()
                    .filter(CollaborationPair::isMutual)
                    .count();

            double mutualRate = pairs.isEmpty() ? 0 : (mutualPairs * 100.0) / pairs.size();

            // Limit to top N
            List<CollaborationPair> topPairs = pairs.stream()
                    .limit(MAX_PAIRS_DISPLAYED)
                    .toList();

            return CollabTopPairsData.builder()
                    .collaborationPairs(topPairs)
                    .totalUniquePairs(pairs.size())
                    .totalCollaborations(totalCollaborations)
                    .mutualCollaborationRate(roundToOneDecimal(mutualRate))
                    .build();
        } catch (Exception e) {
            log.error("Error building Top Collaborators widget for analysis {}", request.getAnalysisId(), e);
            return CollabTopPairsData.builder()
                    .collaborationPairs(List.of())
                    .totalUniquePairs(0)
                    .totalCollaborations(0)
                    .mutualCollaborationRate(0)
                    .build();
        }
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.COLLAB_TOP_PAIRS.getTitle())
                .description(GitWidgetType.COLLAB_TOP_PAIRS.getDescription())
                .visualizationType("LEADERBOARD")
                .styleConfig(WidgetStyleFactory.topCollaboratorsStyle())
                .build();
    }
}
