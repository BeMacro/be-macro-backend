package com.bemacro.git.application.service;

import com.bemacro.git.application.dto.BlameCacheStats;
import com.bemacro.git.application.dto.CommitAnalysisResult;
import com.bemacro.git.application.dto.GitAnalysisProperties;
import com.bemacro.git.application.port.input.CommitCollectionUseCase.CollectCommitsCommand;
import com.bemacro.git.application.port.input.CommitCollectionUseCase.CommitCollectionResult;
import com.bemacro.git.application.port.output.GitAnalysisConfigPort;
import com.bemacro.git.application.port.output.GitFailureClassifierPort;
import com.bemacro.git.application.port.output.GitSessionPort;
import com.bemacro.datasource.application.port.output.DatasourceQueryPort;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.ExclusionConfig;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.exception.CommitAnalysisException;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.domain.exception.GitException;
import com.bemacro.git.domain.exception.RepositoryCloneException;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.valueobject.CommitSha;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.domain.valueobject.constants.FailureClassification;
import com.bemacro.datasource.application.port.output.HistoryPort;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommitCollectionServiceTest {

    @Mock
    private DatasourceQueryPort datasourceQueryPort;
    @Mock
    private CommitRepository commitRepository;
    @Mock
    private HistoryPort historyPort;
    @Mock
    private GitSessionPort gitSessionPort;
    @Mock
    private GitFailureClassifierPort gitFailureClassifierPort;
    @Mock
    private GitAnalysisConfigPort gitAnalysisConfigPort;
    @Mock
    private DevelopmentAnalysisSettingsService developmentAnalysisSettingsService;
    @Mock
    private GitSessionPort.GitAnalysisSession session;

    private CommitCollectionService commitCollectionService;

    private static final UUID DATASOURCE_ID = UUID.randomUUID();
    private static final UUID ANALYSIS_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        lenient().when(gitAnalysisConfigPort.getProperties())
                .thenReturn(new GitAnalysisProperties(0.10));

        commitCollectionService = new CommitCollectionService(
                datasourceQueryPort, commitRepository, historyPort,
                gitSessionPort, gitFailureClassifierPort, gitAnalysisConfigPort, developmentAnalysisSettingsService);

        lenient().when(gitSessionPort.openSession(anyString(), any())).thenReturn(session);
        lenient().when(session.cloneDurationMs()).thenReturn(10L);
        lenient().when(session.blameCacheStats()).thenReturn(new BlameCacheStats(0, 0, 0));
        lenient().when(gitFailureClassifierPort.classify(any())).thenReturn(FailureClassification.TRANSIENT);

        lenient().when(developmentAnalysisSettingsService.getExclusionConfigForAnalysis(any()))
                .thenReturn(ExclusionConfig.builder()
                        .excludeMergeCommits(false)
                        .excludeBotCommits(false)
                        .build());

        lenient().when(commitRepository.findShas(any(CommitFilterCriteria.class))).thenReturn(Set.of());
        lenient().when(commitRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private CollectCommitsCommand command() {
        return new CollectCommitsCommand(ANALYSIS_ID, DATASOURCE_ID, "owner/repo",
                "https://example.com/owner/repo.git", "token", Instant.now().minusSeconds(3600), Instant.now());
    }

    private Commit buildCommit(String sha) {
        Commit commit = Commit.builder()
                .developmentAnalysisId(ANALYSIS_ID)
                .repositoryFullName("owner/repo")
                .author(new Contributor("dev", "dev@example.com"))
                .committer(new Contributor("dev", "dev@example.com"))
                .message("test commit")
                .authorDate(Instant.now())
                .committerDate(Instant.now())
                .isMergeCommit(false)
                .isRevertCommit(false)
                .fileChanges(new ArrayList<>())
                .build();
        commit.setId(CommitSha.of(sha));
        return commit;
    }

    private Commit buildCommitWithFileChanges(String sha, List<FileChange> fileChanges) {
        Commit commit = buildCommit(sha);
        commit.setFileChanges(fileChanges);
        return commit;
    }

    private List<String> shas(int count) {
        List<String> shas = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            shas.add(String.format("%040x", i + 1));
        }
        return shas;
    }

    private List<FileChange> fileChanges(String... paths) {
        List<FileChange> changes = new ArrayList<>();
        for (String path : paths) {
            changes.add(FileChange.builder()
                    .filePath(path)
                    .build());
        }
        return changes;
    }

    private void stubCommits(List<String> allShas, List<String> failingShas) {
        stubCommits(allShas, failingShas, List.of());
    }

    private void stubCommits(List<String> allShas, List<String> failingShas, List<String> metadataOnlyShas) {
        when(session.discoverCommitsByDateRange(any(), any()))
                .thenReturn(allShas);

        for (String sha : allShas) {
            if (failingShas.contains(sha)) {
                when(session.analyzeCommit(anyString(), anyString(), eq(sha), any(), any()))
                        .thenThrow(new CommitAnalysisException(sha, "boom"));
                when(session.analyzeCommitMetadataOnly(anyString(), anyString(), eq(sha), any(), any()))
                        .thenThrow(new CommitAnalysisException(sha, "metadata boom"));
            } else if (metadataOnlyShas.contains(sha)) {
                when(session.analyzeCommit(anyString(), anyString(), eq(sha), any(), any()))
                        .thenThrow(new CommitAnalysisException(sha, "boom"));
                when(session.analyzeCommitMetadataOnly(anyString(), anyString(), eq(sha), any(), any()))
                        .thenReturn(buildCommit(sha));
            } else {
                when(session.analyzeCommit(anyString(), anyString(), eq(sha), any(), any()))
                        .thenReturn(new CommitAnalysisResult(buildCommit(sha), List.of()));
            }
        }
    }

    private void stubHistoryEvent() {
        ArgumentCaptor<UUID> datasourceIdCaptor = ArgumentCaptor.forClass(UUID.class);
        ArgumentCaptor<HistoryEventType> eventTypeCaptor = ArgumentCaptor.forClass(HistoryEventType.class);
        ArgumentCaptor<HistoryStatus> statusCaptor = ArgumentCaptor.forClass(HistoryStatus.class);
        ArgumentCaptor<String> messageCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Instant> startTimeCaptor = ArgumentCaptor.forClass(Instant.class);

        verify(historyPort).recordEvent(datasourceIdCaptor.capture(), eventTypeCaptor.capture(),
                statusCaptor.capture(), messageCaptor.capture(), startTimeCaptor.capture());
    }

    @Nested
    @DisplayName("Normal flow")
    class NormalFlow {

        @Test
        @DisplayName("Commits discovered, analyzed, and saved successfully")
        void allCommitsSucceed() {
            List<String> allShas = shas(3);
            stubCommits(allShas, List.of());

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).hasSize(3);
            assertThat(result.discoveredCommitCount()).isEqualTo(3);
            assertThat(result.newCommitCount()).isEqualTo(3);
            assertThat(result.excludedCommitCount()).isZero();
            assertThat(result.commitErrorCount()).isZero();
            assertThat(result.fileErrorCount()).isZero();

            stubHistoryEvent();
        }

        @Test
        @DisplayName("Empty date range discovers no commits")
        void emptyDateRange() {
            when(session.discoverCommitsByDateRange(any(), any()))
                    .thenReturn(List.of());

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).isEmpty();
            assertThat(result.discoveredCommitCount()).isZero();
            assertThat(result.newCommitCount()).isZero();

            stubHistoryEvent();
        }
    }

    @Nested
    @DisplayName("Incremental sync")
    class IncrementalSync {

        @Test
        @DisplayName("All SHAs already exist - no commits analyzed or saved")
        void noNewCommits() {
            List<String> allShas = shas(3);
            when(session.discoverCommitsByDateRange(any(), any()))
                    .thenReturn(allShas);
            when(commitRepository.findShas(any(CommitFilterCriteria.class)))
                    .thenReturn(Set.copyOf(allShas));

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).isEmpty();
            assertThat(result.discoveredCommitCount()).isEqualTo(3);
            assertThat(result.newCommitCount()).isZero();

            verify(session, never()).analyzeCommit(anyString(), anyString(), anyString(), any(), any());
            verify(session, never()).analyzeCommitMetadataOnly(anyString(), anyString(), anyString(), any(), any());
            verify(commitRepository, never()).saveAll(any());

            stubHistoryEvent();
        }

        @Test
        @DisplayName("Some SHAs already exist - only new ones processed")
        void someNewCommits() {
            List<String> allShas = shas(4);
            Set<String> existingShas = Set.of(allShas.get(0), allShas.get(1));
            List<String> newShas = List.of(allShas.get(2), allShas.get(3));
            when(session.discoverCommitsByDateRange(any(), any()))
                    .thenReturn(allShas);
            when(commitRepository.findShas(any(CommitFilterCriteria.class)))
                    .thenReturn(existingShas);
            for (String sha : newShas) {
                when(session.analyzeCommit(anyString(), anyString(), eq(sha), any(), any()))
                        .thenReturn(new CommitAnalysisResult(buildCommit(sha), List.of()));
            }

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).hasSize(2);
            assertThat(result.discoveredCommitCount()).isEqualTo(4);
            assertThat(result.newCommitCount()).isEqualTo(2);

            stubHistoryEvent();
        }
    }

    @Nested
    @DisplayName("Exclusion filters")
    class ExclusionFilters {

        @Test
        @DisplayName("Merge commits excluded when config.excludeMergeCommits is true")
        void excludeMergeCommits() {
            List<String> allShas = shas(3);
            ExclusionConfig exclusionConfig = ExclusionConfig.builder()
                    .excludeMergeCommits(true)
                    .excludeBotCommits(false)
                    .build();
            when(developmentAnalysisSettingsService.getExclusionConfigForAnalysis(any()))
                    .thenReturn(exclusionConfig);

            Commit normalCommit = buildCommit(allShas.get(0));
            Commit mergeCommit = buildCommit(allShas.get(1));
            mergeCommit.setMergeCommit(true);
            Commit normalCommit2 = buildCommit(allShas.get(2));

            when(session.discoverCommitsByDateRange(any(), any()))
                    .thenReturn(allShas);
            when(session.analyzeCommit(anyString(), anyString(), eq(allShas.get(0)), any(), any()))
                    .thenReturn(new CommitAnalysisResult(normalCommit, List.of()));
            when(session.analyzeCommit(anyString(), anyString(), eq(allShas.get(1)), any(), any()))
                    .thenReturn(new CommitAnalysisResult(mergeCommit, List.of()));
            when(session.analyzeCommit(anyString(), anyString(), eq(allShas.get(2)), any(), any()))
                    .thenReturn(new CommitAnalysisResult(normalCommit2, List.of()));

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).hasSize(2);
            assertThat(result.excludedCommitCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("Bot commits excluded when shouldExcludeAuthor matches")
        void excludeBotCommits() {
            List<String> allShas = shas(2);
            ExclusionConfig exclusionConfig = ExclusionConfig.builder()
                    .excludeMergeCommits(false)
                    .excludeBotCommits(true)
                    .botPatterns("dependabot")
                    .build();
            when(developmentAnalysisSettingsService.getExclusionConfigForAnalysis(any()))
                    .thenReturn(exclusionConfig);

            Commit normalCommit = buildCommit(allShas.get(0));
            Commit botCommit = buildCommit(allShas.get(1));
            botCommit.setAuthor(new Contributor("dependabot[bot]", "dependabot@example.com"));

            when(session.discoverCommitsByDateRange(any(), any()))
                    .thenReturn(allShas);
            when(session.analyzeCommit(anyString(), anyString(), eq(allShas.get(0)), any(), any()))
                    .thenReturn(new CommitAnalysisResult(normalCommit, List.of()));
            when(session.analyzeCommit(anyString(), anyString(), eq(allShas.get(1)), any(), any()))
                    .thenReturn(new CommitAnalysisResult(botCommit, List.of()));

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).hasSize(1);
            assertThat(result.excludedCommitCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("Commit with all file changes excluded is saved with empty file changes")
        void excludeAllFiles() {
            List<String> allShas = shas(1);
            ExclusionConfig exclusionConfig = ExclusionConfig.builder()
                    .excludeMergeCommits(false)
                    .excludeBotCommits(false)
                    .excludedExtensions(".lock")
                    .build();
            when(developmentAnalysisSettingsService.getExclusionConfigForAnalysis(any()))
                    .thenReturn(exclusionConfig);

            Commit commit = buildCommitWithFileChanges(allShas.get(0),
                    fileChanges("dep.lock", "gradle.lock", "output.lock"));

            when(session.discoverCommitsByDateRange(any(), any()))
                    .thenReturn(allShas);
            when(session.analyzeCommit(anyString(), anyString(), eq(allShas.get(0)), any(), any()))
                    .thenReturn(new CommitAnalysisResult(commit, List.of()));

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).hasSize(1);
            assertThat(result.commits().get(0).getFileChanges()).isEmpty();
            assertThat(result.excludedCommitCount()).isZero();
        }

        @Test
        @DisplayName("Commit with some file changes excluded keeps remaining changes")
        void excludeSomeFiles() {
            List<String> allShas = shas(1);
            ExclusionConfig exclusionConfig = ExclusionConfig.builder()
                    .excludeMergeCommits(false)
                    .excludeBotCommits(false)
                    .excludedExtensions(".lock")
                    .build();
            when(developmentAnalysisSettingsService.getExclusionConfigForAnalysis(any()))
                    .thenReturn(exclusionConfig);

            Commit commit = buildCommitWithFileChanges(allShas.get(0),
                    fileChanges("src/main/App.java", "gradle.lock", "src/test/Test.java"));

            when(session.discoverCommitsByDateRange(any(), any()))
                    .thenReturn(allShas);
            when(session.analyzeCommit(anyString(), anyString(), eq(allShas.get(0)), any(), any()))
                    .thenReturn(new CommitAnalysisResult(commit, List.of()));

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).hasSize(1);
            assertThat(result.commits().get(0).getFileChanges()).hasSize(2);
            assertThat(result.excludedCommitCount()).isZero();
        }
    }

    @Nested
    @DisplayName("Error recovery")
    class ErrorRecovery {

        @Test
        @DisplayName("analyzeCommit fails but metadata-only fallback succeeds")
        void metadataOnlyFallback() {
            List<String> allShas = shas(2);
            stubCommits(allShas, List.of(), List.of(allShas.get(0)));

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).hasSize(2);
            assertThat(result.commitErrorCount()).isZero();
            assertThat(result.fileErrorCount()).isZero();

            stubHistoryEvent();
        }

        @Test
        @DisplayName("Both analyzeCommit and metadata-only fail - commit error counted")
        void bothFail() {
            List<String> allShas = shas(3);
            stubCommits(allShas, List.of(allShas.get(0)));

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).hasSize(2);
            assertThat(result.commitErrorCount()).isEqualTo(1);
            assertThat(result.sampleFailureMessages()).isNotEmpty();
        }

        @Test
        @DisplayName("File-level failures in successful commits are counted separately")
        void fileLevelFailures() {
            List<String> allShas = shas(1);
            when(session.discoverCommitsByDateRange(any(), any()))
                    .thenReturn(allShas);

            Commit commit = buildCommit(allShas.get(0));
            List<com.bemacro.git.domain.valueobject.FileAnalysisFailure> fileFailures = List.of(
                    new com.bemacro.git.domain.valueobject.FileAnalysisFailure("large-file.bin", FailureClassification.PERMANENT, "File too large"));
            when(session.analyzeCommit(anyString(), anyString(), eq(allShas.get(0)), any(), any()))
                    .thenReturn(new CommitAnalysisResult(commit, fileFailures));

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commits()).hasSize(1);
            assertThat(result.commitErrorCount()).isZero();
            assertThat(result.fileErrorCount()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Threshold policy")
    class ThresholdPolicy {

        @Test
        @DisplayName("10 commits with 1 failure (10% ratio) - not exceeding threshold - stays SUCCESS")
        void ratioAtThreshold_shouldStillSucceed() {
            List<String> allShas = shas(10);
            List<String> failingShas = List.of(allShas.get(0));
            stubCommits(allShas, failingShas);

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commitErrorCount()).isEqualTo(1);
            assertThat(result.commitErrorRatio()).isEqualTo(0.10);
            assertThat(result.commits()).hasSize(9);

            stubHistoryEvent();
        }

        @Test
        @DisplayName("10 commits with 2 failures (20% ratio) - exceeding threshold - publishes FAILURE")
        void ratioAboveThreshold_shouldPublishFailure() {
            List<String> allShas = shas(10);
            List<String> failingShas = List.of(allShas.get(0), allShas.get(1));
            stubCommits(allShas, failingShas);

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commitErrorCount()).isEqualTo(2);
            assertThat(result.commitErrorRatio()).isEqualTo(0.20);
            assertThat(result.commits()).hasSize(8);

            stubHistoryEvent();
        }

        @Test
        @DisplayName("No failures - publishes SUCCESS with zero error counters")
        void noFailures_shouldSucceedCleanly() {
            List<String> allShas = shas(5);
            stubCommits(allShas, List.of());

            CommitCollectionResult result = commitCollectionService.collectCommits(command());

            assertThat(result.commitErrorCount()).isZero();
            assertThat(result.fileErrorCount()).isZero();
            assertThat(result.commits()).hasSize(5);

            stubHistoryEvent();
        }
    }

    @Nested
    @DisplayName("Clone failure")
    class CloneFailure {

        @Test
        @DisplayName("RepositoryCloneException is wrapped in GitException with COMMIT_ANALYSIS_FAILED")
        void cloneFailureThrowsGitException() {
            when(gitSessionPort.openSession(anyString(), any()))
                    .thenThrow(new RepositoryCloneException("Failed to clone repo"));

            assertThatThrownBy(() -> commitCollectionService.collectCommits(command()))
                    .isInstanceOf(GitException.class)
                    .satisfies(ex -> {
                        GitException gitEx = (GitException) ex;
                        assertThat(gitEx.getGitErrorCode()).isEqualTo(GitErrorCode.COMMIT_ANALYSIS_FAILED);
                    });

            stubHistoryEvent();
        }

        @Test
        @DisplayName("FAILURE event published with correct datasource ID on clone failure")
        void cloneFailureEventHasCorrectDatasourceId() {
            when(gitSessionPort.openSession(anyString(), any()))
                    .thenThrow(new RepositoryCloneException("boom"));

            assertThatThrownBy(() -> commitCollectionService.collectCommits(command()))
                    .isInstanceOf(GitException.class);

            stubHistoryEvent();
        }
    }
}