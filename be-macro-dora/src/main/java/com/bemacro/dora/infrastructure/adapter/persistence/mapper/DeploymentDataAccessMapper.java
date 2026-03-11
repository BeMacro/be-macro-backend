package com.bemacro.dora.infrastructure.adapter.persistence.mapper;

import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DeploymentJpaEntity;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface DeploymentDataAccessMapper {

    Deployment toDomain(DeploymentJpaEntity entity);

    DeploymentJpaEntity toJpaEntity(Deployment domain);

    List<Deployment> toDomainList(List<DeploymentJpaEntity> entities);
}
