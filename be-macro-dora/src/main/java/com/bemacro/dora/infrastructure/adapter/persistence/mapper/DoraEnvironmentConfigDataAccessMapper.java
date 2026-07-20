package com.bemacro.dora.infrastructure.adapter.persistence.mapper;

import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraEnvironmentConfigJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper(componentModel = "spring")
public interface DoraEnvironmentConfigDataAccessMapper {

    DoraEnvironmentConfigDataAccessMapper INSTANCE = Mappers.getMapper(DoraEnvironmentConfigDataAccessMapper.class);

    DoraEnvironmentConfig toDomainEntity(DoraEnvironmentConfigJpaEntity entity);

    DoraEnvironmentConfigJpaEntity toJpaEntity(DoraEnvironmentConfig domain);

    List<DoraEnvironmentConfig> toDomainList(List<DoraEnvironmentConfigJpaEntity> entities);

    List<DoraEnvironmentConfigJpaEntity> toJpaEntityList(List<DoraEnvironmentConfig> domains);
}