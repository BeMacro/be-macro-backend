package com.bemacro.organization.infrastructure.adapter.persistence.mapper;

import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationLevel;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamAncestor;
import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationLevelJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamAncestorJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMembershipJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMetricProviderJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMetricSourceJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.UserJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrganizationDataAccessMapper {

    // ==================== Organization ====================

    @Mapping(target = "levels", source = "levels")
    OrganizationJpaEntity toJpaEntity(Organization domain);

    @Mapping(target = "levels", source = "levels")
    Organization toDomain(OrganizationJpaEntity entity);

    // ==================== OrganizationLevel ====================

    @Mapping(target = "organization", ignore = true)
    OrganizationLevelJpaEntity toJpaEntity(OrganizationLevel domain);

    @Mapping(target = "organization", ignore = true)
    OrganizationLevel toDomain(OrganizationLevelJpaEntity entity);

    // ==================== Team ====================

    @Mapping(target = "organization", ignore = true)
    @Mapping(target = "level", ignore = true)
    @Mapping(target = "parentTeam", ignore = true)
    @Mapping(target = "childTeams", ignore = true)
    TeamJpaEntity toJpaEntity(Team domain);

    @Mapping(target = "organization", ignore = true)
    @Mapping(target = "level", ignore = true)
    @Mapping(target = "parentTeam", ignore = true)
    @Mapping(target = "childTeams", ignore = true)
    Team toDomain(TeamJpaEntity entity);

    // ==================== TeamAncestor ====================

    @Mapping(target = "team", ignore = true)
    @Mapping(target = "ancestor", ignore = true)
    TeamAncestorJpaEntity toJpaEntity(TeamAncestor domain);

    @Mapping(target = "team", ignore = true)
    @Mapping(target = "ancestor", ignore = true)
    TeamAncestor toDomain(TeamAncestorJpaEntity entity);

    // ==================== TeamMembership ====================

    @Mapping(target = "team", ignore = true)
    @Mapping(target = "user", ignore = true)
    TeamMembershipJpaEntity toJpaEntity(TeamMembership domain);

    @Mapping(target = "team", ignore = true)
    @Mapping(target = "user", ignore = true)
    TeamMembership toDomain(TeamMembershipJpaEntity entity);

    // ==================== TeamMetricProvider ====================

    @Mapping(target = "team", ignore = true)
    TeamMetricProviderJpaEntity toJpaEntity(TeamMetricProvider domain);

    @Mapping(target = "team", ignore = true)
    TeamMetricProvider toDomain(TeamMetricProviderJpaEntity entity);

    // ==================== TeamMetricSource ====================

    @Mapping(target = "provider", ignore = true)
    TeamMetricSourceJpaEntity toJpaEntity(TeamMetricSource domain);

    @Mapping(target = "provider", ignore = true)
    TeamMetricSource toDomain(TeamMetricSourceJpaEntity entity);

    // ==================== User ====================

    UserJpaEntity toJpaEntity(User domain);

    User toDomain(UserJpaEntity entity);
}
