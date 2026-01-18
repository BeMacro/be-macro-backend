package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.CommitCollectionUseCase;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.infrastructure.adapter.jgit.CommitAnalyzer;
import com.bemacro.git.infrastructure.adapter.jgit.RepositorySession;
import com.bemacro.git.infrastructure.adapter.jgit.RepositorySession.SessionHandle;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

import com.bemacro.messaging.enums.ActivityType;
import com.bemacro.messaging.event.activity.DatasourceActivityEvent;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Application service for commit collection operations.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommitCollectionService implements CommitCollectionUseCase {

    private final RepositorySession repositorySession;
    private final CommitAnalyzer commitAnalyzer;
    private final CommitRepository commitRepository;
    private final ApplicationEventPublisher publisher;

    @Override
    @Transactional
    public List<Commit> collectCommits(CollectCommitsCommand command) {
        log.info("Starting commit collection: datasourceId={}, repository={}, from={}, to={}",
                command.datasourceId(), command.repositoryUrl(), command.startDate(), command.endDate());

        long startTime = System.currentTimeMillis();
        String status = "SUCCESS";
        String message = "";
        List<Commit> analyzedCommits = new ArrayList<>();

        try (SessionHandle session = repositorySession.create(
                command.repositoryUrl(),
                command.authToken())) {

            String repositoryPath = session.path();

            // Discover commits in date range
            List<String> discoveredShas = commitAnalyzer.discoverCommitsByDateRange(
                    repositoryPath,
                    command.startDate(),
                    command.endDate());

            if (discoveredShas.isEmpty()) {
                log.info("No commits found in date range");
                message = "No new commits found";
                return new ArrayList<>();
            }

            log.info("Discovered {} commits, starting analysis", discoveredShas.size());

            // Analyze commits in parallel using virtual threads
            analyzedCommits = processCommitsInParallel(
                    repositoryPath,
                    command.repositoryUrl(),
                    discoveredShas,
                    command.datasourceId());

            // Save to database
            if (!analyzedCommits.isEmpty()) {
                commitRepository.saveAll(analyzedCommits);
                log.info("Saved {} commits to database", analyzedCommits.size());
            }

            message = "Collected " + analyzedCommits.size() + " commits";
            return analyzedCommits;
        } catch (Exception e) {
            status = "FAILURE";
            message = e.getMessage();
            throw e;
        } finally {
            publisher.publishEvent(new DatasourceActivityEvent(
                    command.datasourceId(),
                    ActivityType.FETCH_COMMITS,
                    "collectCommits",
                    status,
                    message,
                    System.currentTimeMillis() - startTime,
                    "system",
                    Instant.now()));
        }
    }

    /**
     * Processes commits in parallel using virtual threads.
     */
    private List<Commit> processCommitsInParallel(String repositoryPath,
            String repositoryUrl,
            List<String> commitShas,
            java.util.UUID datasourceId) {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {

            List<Future<Commit>> futures = commitShas.stream()
                    .map(sha -> executor.submit(() -> processCommit(repositoryPath, repositoryUrl, sha, datasourceId)))
                    .toList();

            return futures.stream()
                    .map(this::extractResult)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(ArrayList::new));
        }
    }

    /**
     * Processes a single commit.
     */
    private Commit processCommit(String repositoryPath,
            String repositoryUrl,
            String sha,
            java.util.UUID datasourceId) {
        try {
            return commitAnalyzer.analyzeCommit(repositoryPath, repositoryUrl, sha, datasourceId);
        } catch (Exception e) {
            log.error("Failed to analyze commit: {}", sha, e);
            return null;
        }
    }

    /**
     * Extracts result from future.
     */
    private Commit extractResult(Future<Commit> future) {
        try {
            return future.get();
        } catch (Exception e) {
            log.error("Failed to extract commit result", e);
            return null;
        }
    }
}
