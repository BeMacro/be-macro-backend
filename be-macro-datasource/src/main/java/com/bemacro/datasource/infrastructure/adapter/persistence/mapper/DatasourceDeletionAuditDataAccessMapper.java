package com.bemacro.datasource.infrastructure.adapter.persistence.mapper;

import com.bemacro.datasource.domain.entity.DatasourceDeletionAudit;
import com.bemacro.datasource.infrastructure.adapter.persistence.entity.DatasourceDeletionAuditJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface DatasourceDeletionAuditDataAccessMapper {

    DatasourceDeletionAuditDataAccessMapper INSTANCE = Mappers.getMapper(DatasourceDeletionAuditDataAccessMapper.class);

    @Mapping(target = "id", source = "jpaEntity.id")
    @Mapping(target = "createdAt", source = "jpaEntity.createdAt")
    @Mapping(target = "lastModifiedAt", source = "jpaEntity.lastModifiedAt")
    @Mapping(target = "version", source = "jpaEntity.version")
    @Mapping(target = "deletedDatasourceId", source = "jpaEntity.deletedDatasourceId")
    @Mapping(target = "deletedDatasourceName", source = "jpaEntity.deletedDatasourceName")
    @Mapping(target = "scmType", source = "jpaEntity.scmType")
    @Mapping(target = "deletedBy", source = "jpaEntity.deletedBy")
    @Mapping(target = "deletedByUserId", source = "jpaEntity.deletedByUserId")
    @Mapping(target = "deletionReason", source = "jpaEntity.deletionReason")
    DatasourceDeletionAudit toDomain(DatasourceDeletionAuditJpaEntity jpaEntity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "deletedDatasourceId", source = "domain.deletedDatasourceId")
    @Mapping(target = "deletedDatasourceName", source = "domain.deletedDatasourceName")
    @Mapping(target = "scmType", source = "domain.scmType")
    @Mapping(target = "deletedBy", source = "domain.deletedBy")
    @Mapping(target = "deletedByUserId", source = "domain.deletedByUserId")
    @Mapping(target = "deletionReason", source = "domain.deletionReason")
    DatasourceDeletionAuditJpaEntity toJpaEntity(DatasourceDeletionAudit domain);
}