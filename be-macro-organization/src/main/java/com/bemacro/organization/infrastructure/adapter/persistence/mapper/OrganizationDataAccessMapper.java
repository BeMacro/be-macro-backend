package com.bemacro.organization.infrastructure.adapter.persistence.mapper;

import com.bemacro.organization.domain.entity.AuditLog;
import com.bemacro.organization.domain.entity.ExternalIdentity;
import com.bemacro.organization.domain.entity.Invite;
import com.bemacro.organization.domain.entity.MembershipAuditLog;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationLevel;
import com.bemacro.organization.domain.entity.OrganizationMembership;
import com.bemacro.organization.domain.entity.OrganizationSettings;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamAncestor;
import com.bemacro.organization.domain.entity.TeamGroup;
import com.bemacro.organization.domain.entity.TeamGroupMember;
import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.AuditLogJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.ExternalIdentityJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.InviteJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.MembershipAuditLogJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationLevelJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationMembershipJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationSettingsJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamAncestorJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamGroupJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamGroupMemberJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMembershipJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMetricProviderJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMetricSourceJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.UserJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

import java.util.Objects;

@Mapper(componentModel = "spring")
public interface OrganizationDataAccessMapper {

    // ==================== AuditLog ====================

    AuditLogJpaEntity toJpaEntity(AuditLog domain);

    AuditLog toDomain(AuditLogJpaEntity entity);

    // ==================== Organization ====================

    OrganizationJpaEntity toJpaEntity(Organization domain);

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

    // organization/level/parentTeam are mapped as id-only references (not the full graph) so that
    // callers which reload-mutate-save a Team (e.g. TeamService.update()) don't silently null out
    // these foreign keys; reading .getId() off a lazy association only unproxies the id, no extra query.
    @Mapping(target = "organization", expression = "java(toOrganizationReference(entity.getOrganization()))")
    @Mapping(target = "level", expression = "java(toLevelReference(entity.getLevel()))")
    @Mapping(target = "parentTeam", expression = "java(toTeamReference(entity.getParentTeam()))")
    @Mapping(target = "childTeams", ignore = true)
    Team toDomain(TeamJpaEntity entity);

    @Named("toOrganizationReference")
    default Organization toOrganizationReference(OrganizationJpaEntity entity) {
        if (Objects.isNull(entity)) return null;
        Organization org = new Organization();
        org.setId(entity.getId());
        return org;
    }

    @Named("toLevelReference")
    default OrganizationLevel toLevelReference(OrganizationLevelJpaEntity entity) {
        if (Objects.isNull(entity)) return null;
        OrganizationLevel level = new OrganizationLevel();
        level.setId(entity.getId());
        return level;
    }

    @Named("toTeamReference")
    default Team toTeamReference(TeamJpaEntity entity) {
        if (Objects.isNull(entity)) return null;
        Team team = new Team();
        team.setId(entity.getId());
        return team;
    }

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
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    void updateJpaEntityFromDomain(TeamMembership domain, @MappingTarget TeamMembershipJpaEntity entity);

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

    // ==================== ExternalIdentity ====================

    @Mapping(target = "user", ignore = true)
    ExternalIdentityJpaEntity toJpaEntity(ExternalIdentity domain);

    @Mapping(target = "user", ignore = true)
    ExternalIdentity toDomain(ExternalIdentityJpaEntity entity);

    // ==================== OrganizationMembership ====================

    @Mapping(target = "organization", ignore = true)
    @Mapping(target = "user", ignore = true)
    OrganizationMembershipJpaEntity toJpaEntity(OrganizationMembership domain);

    @Mapping(target = "organization", ignore = true)
    @Mapping(target = "user", ignore = true)
    OrganizationMembership toDomain(OrganizationMembershipJpaEntity entity);

    // ==================== MembershipAuditLog ====================

    MembershipAuditLogJpaEntity toJpaEntity(MembershipAuditLog domain);

    MembershipAuditLog toDomain(MembershipAuditLogJpaEntity entity);

    // ==================== TeamGroup ====================

    @Mapping(target = "organization", ignore = true)
    TeamGroupJpaEntity toJpaEntity(TeamGroup domain);

    @Mapping(target = "organization", ignore = true)
    TeamGroup toDomain(TeamGroupJpaEntity entity);

    // ==================== TeamGroupMember ====================

    @Mapping(target = "group", ignore = true)
    @Mapping(target = "team", ignore = true)
    TeamGroupMemberJpaEntity toJpaEntity(TeamGroupMember domain);

    @Mapping(target = "group", ignore = true)
    @Mapping(target = "team", ignore = true)
    TeamGroupMember toDomain(TeamGroupMemberJpaEntity entity);

    // ==================== Invite ====================

    @Mapping(target = "organization", ignore = true)
    InviteJpaEntity toJpaEntity(Invite domain);

    @Mapping(target = "organization", ignore = true)
    Invite toDomain(InviteJpaEntity entity);

    // ==================== OrganizationSettings ====================

    @Mapping(target = "organization", ignore = true)
    OrganizationSettingsJpaEntity toJpaEntity(OrganizationSettings domain);

    @Mapping(target = "organization", ignore = true)
    OrganizationSettings toDomain(OrganizationSettingsJpaEntity entity);
}
