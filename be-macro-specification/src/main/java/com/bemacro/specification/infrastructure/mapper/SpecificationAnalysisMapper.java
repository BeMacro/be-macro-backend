package com.bemacro.specification.infrastructure.mapper;

import com.bemacro.specification.domain.entity.*;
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

    // ═══════════════════════════════════════════════════════════════
    // ENTITY TO RESPONSE
    // ═══════════════════════════════════════════════════════════════

    SpecificationAnalysisResponse toResponse(SpecificationAnalysis entity);

    List<SpecificationAnalysisResponse> toResponseList(List<SpecificationAnalysis> entities);

    // ═══════════════════════════════════════════════════════════════
    // REQUEST TO ENTITY
    // ═══════════════════════════════════════════════════════════════

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "lastSyncAt", ignore = true)
    @Mapping(target = "lastReanalysisAt", ignore = true)
    @Mapping(target = "nextSyncAt", ignore = true)
    @Mapping(target = "lastError", ignore = true)
    @Mapping(target = "totalIssues", ignore = true)
    @Mapping(target = "activeIssues", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    SpecificationAnalysis toEntity(SpecificationAnalysisRequest request);

    // ═══════════════════════════════════════════════════════════════
    // UPDATE ENTITY FROM REQUEST
    // ═══════════════════════════════════════════════════════════════

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "datasourceId", ignore = true)
    @Mapping(target = "platform", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "lastSyncAt", ignore = true)
    @Mapping(target = "lastReanalysisAt", ignore = true)
    @Mapping(target = "nextSyncAt", ignore = true)
    @Mapping(target = "lastError", ignore = true)
    @Mapping(target = "totalIssues", ignore = true)
    @Mapping(target = "activeIssues", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    void updateEntity(SpecificationAnalysisRequest request, @MappingTarget SpecificationAnalysis entity);

    // ═══════════════════════════════════════════════════════════════
    // PHASE MAPPINGS
    // ═══════════════════════════════════════════════════════════════

    PhaseConfigDto toPhaseDto(PhaseConfig entity);

    @Mapping(target = "id", ignore = true)
    PhaseConfig toPhaseEntity(PhaseConfigDto dto);

    List<PhaseConfigDto> toPhaseDtoList(List<PhaseConfig> entities);
    List<PhaseConfig> toPhaseEntityList(List<PhaseConfigDto> dtos);

    // ═══════════════════════════════════════════════════════════════
    // CONFIG MAPPINGS
    // ═══════════════════════════════════════════════════════════════

    DefectConfigDto toDefectConfigDto(DefectConfig entity);
    DefectConfig toDefectConfigEntity(DefectConfigDto dto);

    PolicyConfigDto toPolicyConfigDto(PolicyConfig entity);
    PolicyConfig toPolicyConfigEntity(PolicyConfigDto dto);

    SchedulerConfigDto toSchedulerConfigDto(SchedulerConfig entity);
    SchedulerConfig toSchedulerConfigEntity(SchedulerConfigDto dto);

    IssueTypeConfigDto toIssueTypeConfigDto(IssueTypeConfig entity);
    IssueTypeConfig toIssueTypeConfigEntity(IssueTypeConfigDto dto);
}
