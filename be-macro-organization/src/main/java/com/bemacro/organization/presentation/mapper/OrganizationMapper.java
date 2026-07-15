package com.bemacro.organization.presentation.mapper;

import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationLevel;
import com.bemacro.organization.domain.entity.OrganizationMembership;
import com.bemacro.organization.presentation.dto.MembershipResponse;
import com.bemacro.organization.presentation.dto.OrganizationLevelResponse;
import com.bemacro.organization.presentation.dto.OrganizationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OrganizationMapper {
    
    OrganizationResponse toResponse(Organization organization);
    
    List<OrganizationResponse> toResponseList(List<Organization> organizations);
    
    OrganizationLevelResponse toLevelResponse(OrganizationLevel level);
    
    List<OrganizationLevelResponse> toLevelResponseList(List<OrganizationLevel> levels);

    @Mapping(target = "organizationId", source = "organization.id")
    @Mapping(target = "userId", source = "user.id")
    MembershipResponse toMembershipResponse(OrganizationMembership membership);
}
