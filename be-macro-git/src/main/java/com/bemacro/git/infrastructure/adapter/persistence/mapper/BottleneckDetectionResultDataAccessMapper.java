package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.BottleneckDetectionResult;
import com.bemacro.git.infrastructure.adapter.persistence.entity.BottleneckDetectionResultJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BottleneckDetectionResultDataAccessMapper {

    @Mapping(source = "developmentAnalysisId", target = "analysisId")
    BottleneckDetectionResult toDomain(BottleneckDetectionResultJpaEntity entity);

    @Mapping(target = "id", expression = "java(domain.getId() != null ? domain.getId() : java.util.UUID.randomUUID())")
    @Mapping(source = "developmentAnalysisId", target = "developmentAnalysisId")
    BottleneckDetectionResultJpaEntity toEntity(BottleneckDetectionResult domain);
}
