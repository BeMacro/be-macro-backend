package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.PullRequestCommit;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestCommitJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PullRequestCommitDataAccessMapper {

    PullRequestCommit toDomain(PullRequestCommitJpaEntity entity);

    @Mapping(target = "id", expression = "java(domain.getId() != null ? domain.getId() : java.util.UUID.randomUUID())")
    PullRequestCommitJpaEntity toEntity(PullRequestCommit domain);
}
