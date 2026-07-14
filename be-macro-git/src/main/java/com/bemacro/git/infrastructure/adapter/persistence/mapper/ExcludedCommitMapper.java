package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.ExcludedCommit;
import com.bemacro.git.infrastructure.adapter.persistence.entity.ExcludedCommitJpaEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ExcludedCommitMapper {

    ExcludedCommitJpaEntity toJpaEntity(ExcludedCommit domain);

    ExcludedCommit toDomain(ExcludedCommitJpaEntity entity);
}
