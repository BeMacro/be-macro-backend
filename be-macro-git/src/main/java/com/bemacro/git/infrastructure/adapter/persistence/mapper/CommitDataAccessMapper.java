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
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Mapper(componentModel = "spring")
public interface CommitDataAccessMapper {

    // ==================== COMMIT MAPPINGS ====================

    @Mapping(target = "sha", expression = "java(commit.getId().value())")
    @Mapping(target = "author", expression = "java(toContributorJson(commit.getAuthor()))")
    @Mapping(target = "committer", expression = "java(toContributorJson(commit.getCommitter()))")
    @Mapping(target = "parentShas", expression = "java(commit.getParentShas().toArray(new String[0]))")
    CommitJpaEntity toJpaEntity(Commit commit, UUID datasourceId);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "parentShas",
            expression = "java(entity.getParentShas() != null "
                    + "? new java.util.HashSet<>(java.util.Arrays.asList(entity.getParentShas())) "
                    + ": new java.util.HashSet<>())")
    @Mapping(target = "fileChanges",
            expression = "java(fileChanges != null ? fileChanges : new java.util.ArrayList<>())")
    @Mapping(target = "author", expression = "java(toContributor(entity.getAuthor()))")
    @Mapping(target = "committer", expression = "java(toContributor(entity.getCommitter()))")
    Commit toDomain(CommitJpaEntity entity, List<FileChange> fileChanges);

    @AfterMapping
    default void setCommitId(CommitJpaEntity entity, @MappingTarget Commit commit) {
        commit.setId(CommitSha.of(entity.getSha()));
    }

    // ==================== FILE CHANGE MAPPINGS ====================

    @Mapping(target = "id",
            expression = "java(fileChange.getId() != null ? fileChange.getId() : java.util.UUID.randomUUID())")
    @Mapping(target = "changedLines", expression = "java(toChangedLineJsonList(fileChange.getChangedLines()))")
    FileChangeJpaEntity toJpaEntity(FileChange fileChange);

    @Mapping(target = "changedLines", expression = "java(toChangedLineList(entity.getChangedLines()))")
    FileChange toDomain(FileChangeJpaEntity entity);

    // ==================== NESTED CONVERSIONS ====================

    default ContributorJson toContributorJson(Contributor contributor) {
        if (contributor == null) {
            return null;
        }
        return new ContributorJson(contributor.name(), contributor.email());
    }

    default Contributor toContributor(ContributorJson json) {
        if (json == null) {
            return null;
        }
        return new Contributor(json.getName(), json.getEmail());
    }

    default List<ChangedLineJson> toChangedLineJsonList(List<ChangedLine> changedLines) {
        if (changedLines == null) {
            return new ArrayList<>();
        }
        return changedLines.stream().map(this::toChangedLineJson).toList();
    }

    default ChangedLineJson toChangedLineJson(ChangedLine line) {
        return ChangedLineJson.builder()
                .lineNumber(line.lineNumber())
                .type(line.type().name())
                .previousState(toLineBlameStateJson(line.previousState()))
                .currentState(toLineBlameStateJson(line.currentState()))
                .build();
    }

    default LineBlameStateJson toLineBlameStateJson(LineBlameState state) {
        if (state == null) {
            return null;
        }
        return LineBlameStateJson.builder()
                .content(state.content())
                .authorEmail(state.authorEmail())
                .commitSha(state.commitSha())
                .commitDate(state.commitDate())
                .build();
    }

    default List<ChangedLine> toChangedLineList(List<ChangedLineJson> jsonList) {
        if (jsonList == null) {
            return new ArrayList<>();
        }
        return jsonList.stream().map(this::toChangedLine).toList();
    }

    default ChangedLine toChangedLine(ChangedLineJson json) {
        return ChangedLine.builder()
                .lineNumber(json.getLineNumber())
                .type(ChangeLineType.valueOf(json.getType()))
                .previousState(toLineBlameState(json.getPreviousState()))
                .currentState(toLineBlameState(json.getCurrentState()))
                .build();
    }

    default LineBlameState toLineBlameState(LineBlameStateJson json) {
        if (json == null) {
            return null;
        }
        return new LineBlameState(
                json.getContent(),
                json.getAuthorEmail(),
                json.getCommitSha(),
                json.getCommitDate());
    }
}
