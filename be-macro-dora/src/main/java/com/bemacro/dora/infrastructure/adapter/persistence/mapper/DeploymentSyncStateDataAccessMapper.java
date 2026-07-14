package com.bemacro.dora.infrastructure.adapter.persistence.mapper;

import com.bemacro.dora.domain.entity.DeploymentSyncState;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DeploymentSyncStateJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface DeploymentSyncStateDataAccessMapper {

    DeploymentSyncStateDataAccessMapper INSTANCE = Mappers.getMapper(DeploymentSyncStateDataAccessMapper.class);

    DeploymentSyncState toDomainEntity(DeploymentSyncStateJpaEntity entity);

    DeploymentSyncStateJpaEntity toJpaEntity(DeploymentSyncState domain);
}