package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.CommitCollectionUseCase;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.domain.exception.GitException;
import com.bemacro.git.application.port.output.DatasourcePort;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.infrastructure.adapter.jgit.CommitAnalyzer;
import com.bemacro.git.infrastructure.adapter.jgit.RepositorySession;
import com.bemacro.messaging.event.DatasourceHistoryEvent;
import com.bemacro.messaging.event.HistoryEventType;
import com.bemacro.messaging.event.HistoryStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for collecting commits using JGit.
 * 
 * Felsefe (metric-collector'dan öğrenilen):
 * - Clone all branches (branch agnostic)
 * - JGit ile local'den commit parse et (hızlı, rate limit yok)
 * - Blame analizi ile zengin veri topla
 * - Incremental sync (daha önce analiz edilenleri atla)
 * - Exclusion filters (merge commits, bot commits, file patterns)
 * 
 * NOT: PR bilgileri için ayrıca ScmIntegrationPort kullanılmalı.
 * Bu servis sadece commit analizi yapar.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommitCollectionService implements CommitCollectionUseCase {

        private final DatasourcePort datasourcePort;
        private final CommitRepository commitRepository;
        private final ApplicationEventPublisher eventPublisher;

        // JGit components
        private final RepositorySession repositorySession;
        private final CommitAnalyzer commitAnalyzer;
        private final DevelopmentAnalysisSettingsService developmentAnalysisSettingsService;

        @Override
        @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
        public List<Commit> collectCommits(CollectCommitsCommand command) {
                log.info("Collecting commits via JGit for datasource: {}, dateRange: {} to {}",
                                command.datasourceId(), command.startDate(), command.endDate());

                Instant startTime = Instant.now();
                List<Commit> collectedCommits = new ArrayList<>();

                try {
                        String token = Objects.nonNull(command.authToken())
                                        ? command.authToken()
                                        : datasourcePort.getToken(command.datasourceId());
                        String repositoryUrl = command.repositoryUrl();

                        // 2. Get effective exclusion settings
                        ExclusionConfig exclusionConfig = developmentAnalysisSettingsService
                                        .getExclusionConfigForDatasource(command.datasourceId());

                        log.info("Loaded exclusion config - Merge: {}, Bot: {}",
                                        exclusionConfig.getExcludeMergeCommits(),
                                        exclusionConfig.getExcludeBotCommits());

                        // 3. Get already analyzed commit SHAs (for incremental sync)
                        Set<String> existingCommitShas = commitRepository.findShas(
                                        CommitFilterCriteria.byAnalysis(command.analysisId()));

                        log.info("Found {} existing commits for datasource {}", existingCommitShas.size(),
                                        command.datasourceId());

                        // 4. Clone repository and analyze commits
                        try (var session = repositorySession.create(repositoryUrl, token)) {

                                log.info("Repository cloned in {} ms", session.cloneDurationMs());

                                // 4a. Discover all commits in date range (BRANCH AGNOSTIC)
                                // CommitAnalyzer uses ListMode.ALL to mark all branches
                                List<String> discoveredShas = commitAnalyzer.discoverCommitsByDateRange(
                                                session.repository(),
                                                command.startDate(),
                                                command.endDate());

                                log.info("Discovered {} commits in date range", discoveredShas.size());

                                // 4b. Filter out already analyzed commits (INCREMENTAL)
                                List<String> newCommitShas = discoveredShas.stream()
                                                .filter(sha -> !existingCommitShas.contains(sha))
                                                .collect(Collectors.toList());

                                log.info("Processing {} new commits ({} already exist)",
                                                newCommitShas.size(), discoveredShas.size() - newCommitShas.size());

                                if (newCommitShas.isEmpty()) {
                                        log.info("No new commits to process");
                                        publishHistoryEvent(command.datasourceId(), HistoryEventType.COMMIT_SYNC,
                                                        HistoryStatus.SUCCESS,
                                                        "No new commits to collect",
                                                        startTime);
                                        return collectedCommits;
                                }

                                // 4c. Analyze each commit with blame data
                                List<Commit> commitsToSave = new ArrayList<>();
                                int processedCount = 0;
                                int excludedCount = 0;
                                int errorCount = 0;

                                for (String sha : newCommitShas) {
                                        try {
                                                Commit commit = commitAnalyzer.analyzeCommit(
                                                                session.repository(),
                                                                command.repositoryFullName(),
                                                                repositoryUrl,
                                                                sha,
                                                                command.datasourceId(),
                                                                command.analysisId());

                                                // Apply exclusion filters
                                                if (shouldExcludeCommit(commit, exclusionConfig)) {
                                                        log.debug("Excluding commit: {} (filter match)", sha);
                                                        excludedCount++;
                                                        continue;
                                                }

                                                // Filter file changes based on exclusion patterns
                                                filterFileChanges(commit, exclusionConfig);

                                                commitsToSave.add(commit);
                                                processedCount++;

                                                // Log progress every 100 commits
                                                if (processedCount % 100 == 0) {
                                                        log.info("Processed {} / {} commits", processedCount,
                                                                        newCommitShas.size());
                                                }

                                        } catch (Exception e) {
                                                // IMPORTANT: Even if file analysis fails, try to save commit metadata
                                                // This ensures we don't lose commits due to blame/diff errors
                                                log.warn("Failed to fully analyze commit {}: {}. Attempting to save with empty file changes.",
                                                                sha, e.getMessage());
                                                try {
                                                        Commit partialCommit = commitAnalyzer.analyzeCommitMetadataOnly(
                                                                        session.repository(),
                                                                        command.repositoryFullName(),
                                                                        repositoryUrl,
                                                                        sha,
                                                                        command.datasourceId(),
                                                                        command.analysisId());

                                                        if (!shouldExcludeCommit(partialCommit, exclusionConfig)) {
                                                                commitsToSave.add(partialCommit);
                                                                processedCount++;
                                                                log.info("Saved commit {} with empty file changes",
                                                                                sha);
                                                        } else {
                                                                excludedCount++;
                                                        }
                                                } catch (Exception inner) {
                                                        log.error("Failed to save even commit metadata for {}: {}", sha,
                                                                        inner.getMessage());
                                                        errorCount++;
                                                }
                                        }
                                }

                                log.info("Commits prepared for save: {} (Excluded: {}, Errors: {})",
                                                commitsToSave.size(), excludedCount, errorCount);
                                // 5. Save commits in batches
                                if (!commitsToSave.isEmpty()) {
                                        collectedCommits = commitRepository.saveAll(commitsToSave);
                                        log.info("Saved {} commits to database", collectedCommits.size());
                                }

                                // 6. Publish success event with summary
                                String summary = String.format(
                                                "Collected %d commits via JGit (discovered: %d, excluded: %d, errors: %d)",
                                                collectedCommits.size(), discoveredShas.size(), excludedCount,
                                                errorCount);

                                publishHistoryEvent(command.datasourceId(), HistoryEventType.COMMIT_SYNC,
                                                HistoryStatus.SUCCESS, summary, startTime);
                        }

                        return collectedCommits;

                } catch (Exception e) {
                        log.error("Failed to collect commits for datasource: {}", command.datasourceId(), e);

                        publishHistoryEvent(command.datasourceId(), HistoryEventType.COMMIT_SYNC,
                                        HistoryStatus.FAILURE,
                                        "Failed to collect commits: " + e.getMessage(),
                                        startTime);

                        throw new GitException(GitErrorCode.COMMIT_ANALYSIS_FAILED, "Failed to collect commits", e);
                }
        }

        /**
         * Applies exclusion rules from config.
         * 
         * Felsefe (metric-collector'dan öğrenilen):
         * - Merge commit'leri filtrele (opsiyonel)
         * - Bot commit'leri filtrele
         * - Empty commit'leri atla
         */
        private boolean shouldExcludeCommit(Commit commit, ExclusionConfig config) {
                // Merge commit filter
                if (Boolean.TRUE.equals(config.getExcludeMergeCommits()) && commit.isMergeCommit()) {
                        log.info("Excluding merge commit: {} (date: {}, author: {})",
                                        commit.getId(), commit.getAuthorDate(), commit.getAuthor().name());
                        return true;
                }

                if (Objects.nonNull(commit.getAuthor()) && config.shouldExcludeAuthor(commit.getAuthor().name())) {
                        log.info("Excluding bot commit by {}: {}", commit.getAuthor().name(), commit.getId());
                        return true;
                }

                return false;
        }

        /**
         * Removes file changes that match exclusion patterns (extensions or paths).
         */
        private void filterFileChanges(Commit commit, ExclusionConfig config) {
                List<com.bemacro.git.domain.entity.FileChange> fileChanges = commit.getFileChanges();
                if (CollectionUtils.isEmpty(fileChanges)) {
                        return;
                }

                List<com.bemacro.git.domain.entity.FileChange> filteredChanges = fileChanges.stream()
                                .filter(fileChange -> !config.shouldExcludeFile(fileChange.getFilePath()))
                                .collect(Collectors.toList());

                int removedCount = fileChanges.size() - filteredChanges.size();
                if (removedCount > 0) {
                        log.debug("Filtered {} file changes from commit {} based on exclusion patterns",
                                        removedCount, commit.getId());
                }

                commit.setFileChanges(filteredChanges);
        }

        private void publishHistoryEvent(UUID datasourceId, HistoryEventType eventType,
                        HistoryStatus status, String message, Instant startTime) {
                long durationMs = Duration.between(startTime, Instant.now()).toMillis();

                DatasourceHistoryEvent event = DatasourceHistoryEvent.builder()
                                .datasourceId(datasourceId)
                                .eventType(eventType)
                                .status(status)
                                .message(message)
                                .durationMs(durationMs)
                                .occurredAt(Instant.now())
                                .build();

                eventPublisher.publishEvent(event);
        }
}
