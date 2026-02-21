package com.bemacro.dora.application.port.output;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Port for querying development analysis data (commits, PRs) from the git module.
 * This decouples the DORA module from the git module's internals.
 */
public interface DevelopmentAnalysisQueryPort {

    Optional<CommitBasicInfo> findCommitBySha(List<UUID> analysisIds, String commitSha);

    List<CommitBasicInfo> findCommitsByShas(List<UUID> analysisIds, Set<String> commitShas);

    Optional<PullRequestBasicInfo> findPrByMergeCommitSha(List<UUID> analysisIds, String mergeCommitSha);

    record CommitBasicInfo(
        String sha,
        Instant authorDate,
        String repositoryFullName
    ) {}

    record PullRequestBasicInfo(
        UUID id,
        String title,
        Instant createdAt,
        Instant mergedAt,
        Long cycleTimeCodingMin,
        Long cycleTimePickupMin,
        Long cycleTimeReviewMin,
        Long cycleTimeMergeMin
    ) {}
}
