package com.bemacro.specification.infrastructure.mapper;

import com.bemacro.specification.domain.entity.DefectConfig;
import com.bemacro.specification.domain.entity.PhaseConfig;
import com.bemacro.specification.domain.entity.PolicyConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.model.dto.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;

/**
 * MapStruct mapper for SpecificationAnalysis entities and DTOs.
 */
@Mapper(componentModel = "spring")
public interface SpecificationAnalysisMapper {

    // Entity to Response
    SpecificationAnalysisResponse toResponse(SpecificationAnalysis entity);

    List<SpecificationAnalysisResponse> toResponseList(List<SpecificationAnalysis> entities);

    // Request to Entity
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    SpecificationAnalysis toEntity(SpecificationAnalysisRequest request);

    // Update existing entity from request
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(SpecificationAnalysisRequest request, @MappingTarget SpecificationAnalysis entity);

    // Phase mappings
    PhaseConfigDto toPhaseDto(PhaseConfig entity);
    PhaseConfig toPhaseEntity(PhaseConfigDto dto);

    // Config mappings
    DefectConfigDto toDefectConfigDto(DefectConfig entity);
    DefectConfig toDefectConfigEntity(DefectConfigDto dto);

    PolicyConfigDto toPolicyConfigDto(PolicyConfig entity);
    PolicyConfig toPolicyConfigEntity(PolicyConfigDto dto);
}
