package com.bemacro.datasource.infrastructure.adapter.persistence.mapper;

import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.infrastructure.adapter.persistence.entity.DatasourceHistoryJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface DatasourceHistoryDataAccessMapper {

    DatasourceHistoryDataAccessMapper INSTANCE = Mappers.getMapper(DatasourceHistoryDataAccessMapper.class);

    @Mapping(target = "id", source = "jpaEntity.id")
    @Mapping(target = "createdAt", source = "jpaEntity.createdAt")
    @Mapping(target = "lastModifiedAt", source = "jpaEntity.lastModifiedAt")
    @Mapping(target = "version", source = "jpaEntity.version")
    @Mapping(target = "datasourceId", source = "jpaEntity.datasourceId")
    @Mapping(target = "eventType", source = "jpaEntity.eventType")
    @Mapping(target = "status", source = "jpaEntity.status")
    @Mapping(target = "message", source = "jpaEntity.message")
    @Mapping(target = "endpoint", source = "jpaEntity.endpoint")
    @Mapping(target = "durationMs", source = "jpaEntity.durationMs")
    @Mapping(target = "occurredAt", source = "jpaEntity.occurredAt")
    @Mapping(target = "triggerUser", source = "jpaEntity.triggerUser")
    @Mapping(target = "errorDetails", source = "jpaEntity.errorDetails")
    DatasourceHistory toDomain(DatasourceHistoryJpaEntity jpaEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "datasourceId", source = "domain.datasourceId")
    @Mapping(target = "eventType", source = "domain.eventType")
    @Mapping(target = "status", source = "domain.status")
    @Mapping(target = "message", source = "domain.message")
    @Mapping(target = "endpoint", source = "domain.endpoint")
    @Mapping(target = "durationMs", source = "domain.durationMs")
    @Mapping(target = "occurredAt", source = "domain.occurredAt")
    @Mapping(target = "triggerUser", source = "domain.triggerUser")
    @Mapping(target = "errorDetails", source = "domain.errorDetails")
    DatasourceHistoryJpaEntity toJpaEntity(DatasourceHistory domain);
}