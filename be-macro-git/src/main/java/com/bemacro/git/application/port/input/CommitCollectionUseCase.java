package com.bemacro.git.application.port.input;

import com.bemacro.git.domain.entity.Commit;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Use case for collecting commits from a repository.
 *
 * @author Ömer Karabaş
 */
public interface CommitCollectionUseCase {

    /**
     * Collects commits from a repository within a date range.
     *
     * @param command the command containing repository details
     * @return collected commits plus error/classification counters
     */
    CommitCollectionResult collectCommits(CollectCommitsCommand command);

    /**
     * Command for collecting commits.
     */
    record CollectCommitsCommand(
            UUID analysisId,
            UUID datasourceId,
            String repositoryFullName,
            String repositoryUrl,
            String authToken,
            Instant startDate,
            Instant endDate) {
    }

    /**
     * Result of a commit collection run.
     *
     * {@code commitErrorCount} counts commits where even the metadata-only fallback
     * failed (the commit could not be saved at all). {@code fileErrorCount} counts
     * individual file diffs that failed within otherwise-successful commits — those
     * commits are still saved, just missing that file's changes.
     *
     * @param commits               successfully collected (and saved) commits
     * @param discoveredCommitCount total commits found in the date range across all branches
     * @param newCommitCount        commits not already analyzed (subset actually processed)
     * @param excludedCommitCount   commits dropped by exclusion filters (merge/bot/etc.)
     * @param commitErrorCount      commits that failed completely (metadata-only fallback also failed)
     * @param fileErrorCount        individual file-diff analysis failures
     * @param permanentFailureCount failures classified as PERMANENT (deterministic, corrupt/missing data)
     * @param transientFailureCount failures classified as TRANSIENT (I/O/API level)
     * @param sampleFailureMessages bounded sample of failure descriptions, for diagnostics
     */
    record CommitCollectionResult(
            List<Commit> commits,
            int discoveredCommitCount,
            int newCommitCount,
            int excludedCommitCount,
            int commitErrorCount,
            int fileErrorCount,
            int permanentFailureCount,
            int transientFailureCount,
            List<String> sampleFailureMessages) {

        /**
         * Ratio of commits that failed completely, relative to commits actually processed.
         * Returns 0.0 when there was nothing to process (avoids a divide-by-zero false FAILED).
         */
        public double commitErrorRatio() {
            return newCommitCount == 0 ? 0.0 : (double) commitErrorCount / newCommitCount;
        }
    }
}
