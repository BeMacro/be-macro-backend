package com.bemacro.git.application.service;

import com.bemacro.git.application.dto.BlameCacheStats;
import com.bemacro.git.application.dto.CommitAnalysisResult;
import com.bemacro.git.application.port.input.CommitCollectionUseCase;
import com.bemacro.git.application.port.output.GitAnalysisConfigPort;
import com.bemacro.git.application.port.output.GitFailureClassifierPort;
import com.bemacro.git.application.port.output.GitSessionPort;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.domain.exception.GitException;
import com.bemacro.datasource.application.port.output.DatasourceQueryPort;
import com.bemacro.datasource.application.port.output.HistoryPort;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.valueobject.FileAnalysisFailure;
import com.bemacro.git.domain.valueobject.constants.FailureClassification;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.apache.commons.collections4.CollectionUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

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

        private final DatasourceQueryPort datasourceQueryPort;
        private final CommitRepository commitRepository;
        private final HistoryPort historyPort;

        private final GitSessionPort gitSessionPort;
        private final GitFailureClassifierPort gitFailureClassifierPort;
        private final GitAnalysisConfigPort gitAnalysisConfigPort;
        private final DevelopmentAnalysisSettingsService developmentAnalysisSettingsService;

        private static final int MAX_SAMPLE_FAILURES = 20;

        @Override
        @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
        public CommitCollectionResult collectCommits(CollectCommitsCommand command) {
                log.info("Collecting commits via JGit for datasource: {}, dateRange: {} to {}",
                                command.datasourceId(), command.startDate(), command.endDate());

                Instant startTime = Instant.now();
                List<Commit> collectedCommits = new ArrayList<>();

                try {
                        String token = Objects.nonNull(command.authToken())
                                        ? command.authToken()
                                        : datasourceQueryPort.getToken(command.datasourceId());
                        String repositoryUrl = command.repositoryUrl();

                        // 2. Get effective exclusion settings
                        ExclusionConfig exclusionConfig = developmentAnalysisSettingsService
                                        .getExclusionConfigForAnalysis(command.analysisId());

                        log.info("Loaded exclusion config - Merge: {}, Bot: {}",
                                        exclusionConfig.getExcludeMergeCommits(),
                                        exclusionConfig.getExcludeBotCommits());

                        // 3. Get already analyzed commit SHAs (for incremental sync)
                        Set<String> existingCommitShas = commitRepository.findShas(
                                        CommitFilterCriteria.byAnalysis(command.analysisId()));

                        log.info("Found {} existing commits for datasource {}", existingCommitShas.size(),
                                        command.datasourceId());

                        // 4. Clone repository and analyze commits
                        try (var session = gitSessionPort.openSession(repositoryUrl, token)) {

                                log.info("Repository cloned in {} ms", session.cloneDurationMs());

                                // 4a. Discover all commits in date range (BRANCH AGNOSTIC)
                                List<String> discoveredShas = session.discoverCommitsByDateRange(
                                                command.startDate(),
                                                command.endDate());

                                log.info("Discovered {} commits in date range", discoveredShas.size());

                                // 4b. Filter out already analyzed commits (INCREMENTAL)
                                List<String> newCommitShas = discoveredShas.stream()
                                                .filter(sha -> !existingCommitShas.contains(sha))
                                                .toList();

                                log.info("Processing {} new commits ({} already exist)",
                                                newCommitShas.size(), discoveredShas.size() - newCommitShas.size());

                                if (newCommitShas.isEmpty()) {
                                        log.info("No new commits to process");
                                        historyPort.recordEvent(command.datasourceId(), HistoryEventType.COMMIT_SYNC,
                                                        HistoryStatus.SUCCESS,
                                                        "No new commits to collect",
                                                        startTime);
                                        return new CommitCollectionResult(collectedCommits,
                                                        discoveredShas.size(), 0, 0, 0, 0, 0, 0, List.of());
                                }

                                // 4c. Analyze each commit with blame data
                                List<Commit> commitsToSave = new ArrayList<>();
                                List<FileAnalysisFailure> allFailures = new ArrayList<>();
                                int processedCount = 0;
                                int excludedCount = 0;
                                int commitErrorCount = 0;
                                int fileErrorCount = 0;

                                for (String sha : newCommitShas) {
                                        try {
                                                CommitAnalysisResult analysisResult = session.analyzeCommit(
                                                                command.repositoryFullName(),
                                                                repositoryUrl,
                                                                sha,
                                                                command.datasourceId(),
                                                                command.analysisId());
                                                Commit commit = analysisResult.commit();
                                                fileErrorCount += analysisResult.fileFailures().size();
                                                allFailures.addAll(analysisResult.fileFailures());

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
                                                FailureClassification classification = gitFailureClassifierPort.classify(e);
                                                log.warn("Failed to fully analyze commit {} [{}]: {}. Attempting to save with empty file changes.",
                                                                sha, classification, e.getMessage());
                                                try {
                                                        Commit partialCommit = session.analyzeCommitMetadataOnly(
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
                                                        FailureClassification innerClassification = gitFailureClassifierPort
                                                                        .classify(inner);
                                                        log.error("Failed to save even commit metadata for {} [{}]: {}",
                                                                        sha, innerClassification, inner.getMessage());
                                                        commitErrorCount++;
                                                        allFailures.add(new FileAnalysisFailure(sha, innerClassification,
                                                                        inner.getMessage()));
                                                }
                                        }
                                }

                                log.info("Blame cache stats: hits={}, misses={}, entries={}",
                                                session.blameCacheStats().hits(), session.blameCacheStats().misses(), session.blameCacheStats().size());

                                log.info("Commits prepared for save: {} (Excluded: {}, CommitErrors: {}, FileErrors: {})",
                                                commitsToSave.size(), excludedCount, commitErrorCount, fileErrorCount);
                                // 5. Save commits in batches
                                if (!commitsToSave.isEmpty()) {
                                        collectedCommits = commitRepository.saveAll(commitsToSave);
                                        log.info("Saved {} commits to database", collectedCommits.size());
                                }

                                long permanentFailureCount = allFailures.stream()
                                                .filter(failure -> failure.classification() == FailureClassification.PERMANENT)
                                                .count();
                                long transientFailureCount = allFailures.size() - permanentFailureCount;

                                double commitErrorRatio = newCommitShas.isEmpty()
                                                ? 0.0
                                                : (double) commitErrorCount / newCommitShas.size();
                                double threshold = gitAnalysisConfigPort.getProperties().analysisFailureRatioThreshold();
                                boolean thresholdExceeded = commitErrorRatio > threshold;

                                List<String> sampleFailures = allFailures.stream()
                                                .limit(MAX_SAMPLE_FAILURES)
                                                .map(failure -> String.format("%s [%s]: %s", failure.filePath(),
                                                                failure.classification(), failure.message()))
                                                .toList();

                                // 6. Publish outcome event with summary.
                                // A commit-error ratio above the configured threshold is NOT reported as
                                // success: publishing SUCCESS regardless of errorCount was the exact
                                // silent-failure bug this policy closes (see analysis-report.md Faz B).
                                String summary = String.format(
                                                "Collected %d commits via JGit (discovered: %d, excluded: %d, commitErrors: %d, fileErrors: %d, permanent: %d, transient: %d)",
                                                collectedCommits.size(), discoveredShas.size(), excludedCount,
                                                commitErrorCount, fileErrorCount, permanentFailureCount,
                                                transientFailureCount);

                                if (thresholdExceeded) {
                                        log.warn("Commit failure ratio {}% exceeded threshold {}% for datasource {} ({}/{} commits failed)",
                                                        String.format("%.1f", commitErrorRatio * 100),
                                                        String.format("%.1f", threshold * 100),
                                                        command.datasourceId(), commitErrorCount, newCommitShas.size());
                                        historyPort.recordEvent(command.datasourceId(), HistoryEventType.COMMIT_SYNC,
                                                        HistoryStatus.FAILURE, summary, startTime);
                                } else {
                                        if (commitErrorCount > 0 || fileErrorCount > 0) {
                                                log.warn("Commit collection completed with errors below threshold for datasource {}: {}",
                                                                command.datasourceId(), summary);
                                        }
                                        historyPort.recordEvent(command.datasourceId(), HistoryEventType.COMMIT_SYNC,
                                                        HistoryStatus.SUCCESS, summary, startTime);
                                }

                                return new CommitCollectionResult(collectedCommits, discoveredShas.size(),
                                                newCommitShas.size(), excludedCount, commitErrorCount, fileErrorCount,
                                                (int) permanentFailureCount, (int) transientFailureCount, sampleFailures);
                        }

                } catch (Exception e) {
                        log.error("Failed to collect commits for datasource: {}", command.datasourceId(), e);

                        historyPort.recordEvent(command.datasourceId(), HistoryEventType.COMMIT_SYNC,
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
                                .toList();

                int removedCount = fileChanges.size() - filteredChanges.size();
                if (removedCount > 0) {
                        log.debug("Filtered {} file changes from commit {} based on exclusion patterns",
                                        removedCount, commit.getId());
                }

                commit.setFileChanges(filteredChanges);
        }
}
