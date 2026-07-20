package com.bemacro.specification.infrastructure.adapter.persistence.mapper;

import com.bemacro.domain.entity.WorkItemSource;
import com.bemacro.specification.infrastructure.adapter.persistence.entity.WorkItemSourceJpaEntity;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface WorkItemSourceMapper {

    WorkItemSourceJpaEntity toJpaEntity(WorkItemSource domain);

    WorkItemSource toDomain(WorkItemSourceJpaEntity entity);

    List<WorkItemSourceJpaEntity> toJpaEntityList(List<WorkItemSource> domains);

    List<WorkItemSource> toDomainList(List<WorkItemSourceJpaEntity> entities);
}
