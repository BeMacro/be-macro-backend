package com.bemacro.organization.presentation.mapper;

import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.presentation.dto.TeamMetricProviderResponse;
import com.bemacro.organization.presentation.dto.TeamMetricSourceResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TeamMetricProviderMapper {
    
    @Mapping(target = "teamId", source = "team.id")
    @Mapping(target = "sources", source = "sources")
    TeamMetricProviderResponse toResponse(TeamMetricProvider provider);
    
    List<TeamMetricProviderResponse> toResponseList(List<TeamMetricProvider> providers);
    
    TeamMetricSourceResponse toSourceResponse(TeamMetricSource source);
    
    List<TeamMetricSourceResponse> toSourceResponseList(List<TeamMetricSource> sources);
}
