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
     * @return list of collected commits
     */
    List<Commit> collectCommits(CollectCommitsCommand command);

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
}
