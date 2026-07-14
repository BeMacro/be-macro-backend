package com.bemacro.settings.infrastructure.adapter.persistence.mapper;

import com.bemacro.settings.domain.entity.WorkScheduleConfig;
import com.bemacro.settings.infrastructure.adapter.persistence.entity.WorkScheduleConfigJpaEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface WorkScheduleConfigMapper {

    WorkScheduleConfigJpaEntity toJpaEntity(WorkScheduleConfig domain);

    WorkScheduleConfig toDomain(WorkScheduleConfigJpaEntity entity);
}
