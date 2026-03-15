package com.bemacro.organization.presentation.mapper;

import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.presentation.dto.TeamMembershipResponse;
import com.bemacro.organization.presentation.dto.TeamResponse;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;
import java.util.Set;

@Mapper(componentModel = "spring")
public interface TeamMapper {

    @Mapping(target = "organizationId", source = "organization.id")
    @Mapping(target = "level", source = "level")
    @Mapping(target = "parentTeamId", source = "parentTeam.id")
    @Mapping(target = "children", ignore = true)
    TeamResponse toResponse(Team team);

    List<TeamResponse> toResponseList(List<Team> teams);

    @Named("toTreeResponse")
    @Mapping(target = "organizationId", source = "organization.id")
    @Mapping(target = "level", source = "level")
    @Mapping(target = "parentTeamId", source = "parentTeam.id")
    @Mapping(target = "children", source = "childTeams", qualifiedByName = "toTreeResponseSet")
    TeamResponse toTreeResponse(Team team);

    @Named("toTreeResponseSet")
    @IterableMapping(qualifiedByName = "toTreeResponse")
    Set<TeamResponse> toTreeResponseSet(Set<Team> teams);

    @IterableMapping(qualifiedByName = "toTreeResponse")
    List<TeamResponse> toTreeResponseList(List<Team> teams);

    @Mapping(target = "teamId", source = "team.id")
    @Mapping(target = "teamName", source = "team.name")
    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "userEmail", source = "user.email")
    @Mapping(target = "userFullName", source = "user.fullName")
    TeamMembershipResponse toMembershipResponse(TeamMembership membership);

    List<TeamMembershipResponse> toMembershipResponseList(List<TeamMembership> memberships);
}
