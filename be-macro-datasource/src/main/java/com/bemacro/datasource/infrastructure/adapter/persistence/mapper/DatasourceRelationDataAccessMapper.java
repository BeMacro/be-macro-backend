package com.bemacro.datasource.infrastructure.adapter.persistence.mapper;

import com.bemacro.datasource.domain.entity.DatasourceRelation;
import com.bemacro.datasource.infrastructure.adapter.persistence.entity.DatasourceRelationJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface DatasourceRelationDataAccessMapper {

    DatasourceRelationDataAccessMapper INSTANCE = Mappers.getMapper(DatasourceRelationDataAccessMapper.class);

    @Mapping(target = "id", source = "jpaEntity.id")
    @Mapping(target = "createdAt", source = "jpaEntity.createdAt")
    @Mapping(target = "lastModifiedAt", source = "jpaEntity.lastModifiedAt")
    @Mapping(target = "version", source = "jpaEntity.version")
    @Mapping(target = "datasourceId", source = "jpaEntity.datasourceId")
    @Mapping(target = "relatedEntityId", source = "jpaEntity.relatedEntityId")
    @Mapping(target = "relatedEntityType", source = "jpaEntity.relatedEntityType")
    DatasourceRelation toDomain(DatasourceRelationJpaEntity jpaEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "datasourceId", source = "domain.datasourceId")
    @Mapping(target = "relatedEntityId", source = "domain.relatedEntityId")
    @Mapping(target = "relatedEntityType", source = "domain.relatedEntityType")
    DatasourceRelationJpaEntity toJpaEntity(DatasourceRelation domain);
}