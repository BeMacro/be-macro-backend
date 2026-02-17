package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.CommitSha;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.git.domain.valueobject.LineBlameState;
import com.bemacro.git.domain.valueobject.constants.ChangeLineType;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity.ContributorJson;
import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChangeJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChangeJpaEntity.ChangedLineJson;
import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChangeJpaEntity.LineBlameStateJson;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Mapper for converting between domain and JPA entities.
 *
 * @author Ömer Karabaş
 */
@Component
public class CommitDataAccessMapper {

    // ==================== COMMIT MAPPINGS ====================

    public CommitJpaEntity toJpaEntity(Commit commit, UUID datasourceId) {
        return CommitJpaEntity.builder()
                .sha(commit.getId().value())
                .developmentAnalysisId(commit.getDevelopmentAnalysisId())
                .datasourceId(datasourceId)
                .repositoryFullName(commit.getRepositoryFullName())
                .message(commit.getMessage())
                .author(toContributorJson(commit.getAuthor()))
                .committer(toContributorJson(commit.getCommitter()))
                .authorDate(commit.getAuthorDate())
                .committerDate(commit.getCommitterDate())
                .parentShas(commit.getParentShas().toArray(new String[0]))
                .isMergeCommit(commit.isMergeCommit())
                .isRevertCommit(commit.isRevertCommit())
                .revertedCommitSha(commit.getRevertedCommitSha())
                .isReverted(commit.isReverted())
                .revertedByCommitSha(commit.getRevertedByCommitSha())
                .branchName(commit.getBranchName())
                .webUrl(commit.getWebUrl())
                .platform(commit.getPlatform())
                .rawJson(commit.getRawJson())
                // Computed metrics
                .workTypeNewWorkLines(commit.getWorkTypeNewWorkLines())
                .workTypeRefactorLines(commit.getWorkTypeRefactorLines())
                .workTypeChurnLines(commit.getWorkTypeChurnLines())
                .workTypeHelpOthersLines(commit.getWorkTypeHelpOthersLines())
                .workTypeDeletedLines(commit.getWorkTypeDeletedLines())
                .contributionScore(commit.getContributionScore())
                .computedTotalAdditions(commit.getComputedTotalAdditions())
                .computedTotalDeletions(commit.getComputedTotalDeletions())
                .computedFilesChanged(commit.getComputedFilesChanged())
                .configHash(commit.getConfigHash())
                .metricsCalculatedAt(commit.getMetricsCalculatedAt())
                .build();
    }

    public Commit toDomain(CommitJpaEntity entity, List<FileChange> fileChanges) {
        Commit commit = Commit.builder()
                .developmentAnalysisId(entity.getDevelopmentAnalysisId())
                .repositoryFullName(entity.getRepositoryFullName())
                .message(entity.getMessage())
                .author(toContributor(entity.getAuthor()))
                .committer(toContributor(entity.getCommitter()))
                .authorDate(entity.getAuthorDate())
                .committerDate(entity.getCommitterDate())
                .parentShas(entity.getParentShas() != null ? new HashSet<>(Arrays.asList(entity.getParentShas()))
                        : new HashSet<>())
                .isMergeCommit(entity.isMergeCommit())
                .isRevertCommit(entity.isRevertCommit())
                .revertedCommitSha(entity.getRevertedCommitSha())
                .isReverted(entity.isReverted())
                .revertedByCommitSha(entity.getRevertedByCommitSha())
                .branchName(entity.getBranchName())
                .webUrl(entity.getWebUrl())
                .platform(entity.getPlatform())
                .rawJson(entity.getRawJson())
                .fileChanges(fileChanges != null ? fileChanges : new ArrayList<>())
                // Computed metrics
                .workTypeNewWorkLines(entity.getWorkTypeNewWorkLines())
                .workTypeRefactorLines(entity.getWorkTypeRefactorLines())
                .workTypeChurnLines(entity.getWorkTypeChurnLines())
                .workTypeHelpOthersLines(entity.getWorkTypeHelpOthersLines())
                .workTypeDeletedLines(entity.getWorkTypeDeletedLines())
                .contributionScore(entity.getContributionScore())
                .computedTotalAdditions(entity.getComputedTotalAdditions())
                .computedTotalDeletions(entity.getComputedTotalDeletions())
                .computedFilesChanged(entity.getComputedFilesChanged())
                .configHash(entity.getConfigHash())
                .metricsCalculatedAt(entity.getMetricsCalculatedAt())
                .build();

        commit.setId(CommitSha.of(entity.getSha()));
        return commit;
    }

    // ==================== FILE CHANGE MAPPINGS ====================

    public FileChangeJpaEntity toJpaEntity(FileChange fileChange) {
        return FileChangeJpaEntity.builder()
                .id(fileChange.getId() != null ? fileChange.getId() : UUID.randomUUID())
                .commitSha(fileChange.getCommitSha())
                .filePath(fileChange.getFilePath())
                .changeType(fileChange.getChangeType())
                .oldFilePath(fileChange.getOldFilePath())
                .changedLines(toChangedLineJsonList(fileChange.getChangedLines()))
                .build();
    }

    public FileChange toDomain(FileChangeJpaEntity entity) {
        return FileChange.builder()
                .id(entity.getId())
                .commitSha(entity.getCommitSha())
                .filePath(entity.getFilePath())
                .changeType(entity.getChangeType())
                .oldFilePath(entity.getOldFilePath())
                .changedLines(toChangedLineList(entity.getChangedLines()))
                .build();
    }

    // ==================== HELPER METHODS ====================

    private ContributorJson toContributorJson(Contributor contributor) {
        if (contributor == null)
            return null;
        return new ContributorJson(contributor.name(), contributor.email());
    }

    private Contributor toContributor(ContributorJson json) {
        if (json == null)
            return null;
        return new Contributor(json.getName(), json.getEmail());
    }

    private List<ChangedLineJson> toChangedLineJsonList(List<ChangedLine> changedLines) {
        if (changedLines == null)
            return new ArrayList<>();
        return changedLines.stream()
                .map(this::toChangedLineJson)
                .collect(Collectors.toList());
    }

    private ChangedLineJson toChangedLineJson(ChangedLine line) {
        return ChangedLineJson.builder()
                .lineNumber(line.lineNumber())
                .type(line.type().name())
                .previousState(toLineBlameStateJson(line.previousState()))
                .currentState(toLineBlameStateJson(line.currentState()))
                .build();
    }

    private LineBlameStateJson toLineBlameStateJson(LineBlameState state) {
        if (state == null)
            return null;
        return LineBlameStateJson.builder()
                .content(state.content())
                .authorEmail(state.authorEmail())
                .commitSha(state.commitSha())
                .commitDate(state.commitDate())
                .build();
    }

    private List<ChangedLine> toChangedLineList(List<ChangedLineJson> jsonList) {
        if (jsonList == null)
            return new ArrayList<>();
        return jsonList.stream()
                .map(this::toChangedLine)
                .collect(Collectors.toList());
    }

    private ChangedLine toChangedLine(ChangedLineJson json) {
        return ChangedLine.builder()
                .lineNumber(json.getLineNumber())
                .type(ChangeLineType.valueOf(json.getType()))
                .previousState(toLineBlameState(json.getPreviousState()))
                .currentState(toLineBlameState(json.getCurrentState()))
                .build();
    }

    private LineBlameState toLineBlameState(LineBlameStateJson json) {
        if (json == null)
            return null;
        return new LineBlameState(
                json.getContent(),
                json.getAuthorEmail(),
                json.getCommitSha(),
                json.getCommitDate());
    }
}
