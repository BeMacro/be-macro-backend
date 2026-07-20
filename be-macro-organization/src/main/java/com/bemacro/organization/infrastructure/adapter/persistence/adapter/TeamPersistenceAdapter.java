package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.SortDirection;
import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationLevel;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamAncestor;
import com.bemacro.organization.domain.enums.TeamStatus;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationLevelJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamAncestorJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.TeamAncestorJpaRepository;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.TeamJpaRepository;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.TeamSpecification;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TeamPersistenceAdapter implements TeamRepository {

    private final TeamJpaRepository teamJpaRepository;
    private final TeamAncestorJpaRepository ancestorJpaRepository;
    private final OrganizationDataAccessMapper mapper;
    private final EntityManager entityManager;

    @Override
    public Organization getOrganizationReference(UUID id) {
        Organization org = new Organization();
        org.setId(id);
        return org;
    }

    @Override
    public OrganizationLevel getLevelReference(UUID id) {
        OrganizationLevel level = new OrganizationLevel();
        level.setId(id);
        return level;
    }

    @Override
    public Team getTeamReference(UUID id) {
        Team team = new Team();
        team.setId(id);
        return team;
    }

    @Override
    public Team save(Team team) {
        TeamJpaEntity jpaEntity = mapper.toJpaEntity(team);
        // The domain entity carries no @Version; without copying the current DB version onto
        // the freshly-mapped (detached) entity, Hibernate can't tell an update from an insert
        // and rejects the save with "Detached entity ... uninitialized version value".
        if (Objects.nonNull(team.getId())) {
            teamJpaRepository.findById(team.getId())
                    .ifPresent(existing -> jpaEntity.setVersion(existing.getVersion()));
        }
        if (Objects.nonNull(team.getOrganization())) {
            jpaEntity.setOrganization(
                entityManager.getReference(OrganizationJpaEntity.class, team.getOrganization().getId()));
        }
        if (Objects.nonNull(team.getLevel())) {
            jpaEntity.setLevel(
                entityManager.getReference(OrganizationLevelJpaEntity.class, team.getLevel().getId()));
        }
        if (Objects.nonNull(team.getParentTeam())) {
            jpaEntity.setParentTeam(
                entityManager.getReference(TeamJpaEntity.class, team.getParentTeam().getId()));
        }
        TeamJpaEntity saved = teamJpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Team> findById(UUID id) {
        return teamJpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public void updateStatusForTeams(Set<UUID> teamIds, TeamStatus status) {
        if (CollectionUtils.isEmpty(teamIds)) {
            return;
        }
        teamJpaRepository.bulkUpdateStatus(teamIds, status, Instant.now());
    }

    @Override
    public List<Team> findByOrganizationId(UUID orgId) {
        return teamJpaRepository.findByOrganizationId(orgId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Team> findByParentTeamId(UUID parentTeamId) {
        return teamJpaRepository.findByParentTeamId(parentTeamId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Team> findRootTeamsByOrganizationId(UUID orgId) {
        return teamJpaRepository.findRootTeamsByOrganizationId(orgId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        teamJpaRepository.deleteById(id);
    }

    @Override
    public void deleteAncestorsForTeams(java.util.Collection<UUID> teamIds) {
        if (CollectionUtils.isEmpty(teamIds)) {
            return;
        }
        ancestorJpaRepository.deleteByTeamIdIn(teamIds);
    }

    @Override
    public void saveAncestors(List<TeamAncestor> ancestors) {
        List<TeamAncestorJpaEntity> jpaEntities = ancestors.stream()
                .map(a -> {
                    TeamAncestorJpaEntity jpa = mapper.toJpaEntity(a);
                    if (Objects.nonNull(a.getTeam())) {
                        jpa.setTeam(entityManager.getReference(TeamJpaEntity.class, a.getTeam().getId()));
                    }
                    if (Objects.nonNull(a.getAncestor())) {
                        jpa.setAncestor(entityManager.getReference(TeamJpaEntity.class, a.getAncestor().getId()));
                    }
                    return jpa;
                })
                .toList();
        ancestorJpaRepository.saveAll(jpaEntities);
    }

    @Override
    public Set<UUID> findDescendantTeamIds(UUID teamId) {
        return teamJpaRepository.findDescendantTeamIds(teamId);
    }

    @Override
    public Set<UUID> findAncestorTeamIds(UUID teamId) {
        return teamJpaRepository.findAncestorTeamIds(teamId);
    }

    @Override
    public List<Team> findByOrganizationIdWithLevel(UUID organizationId) {
        return teamJpaRepository.findByOrganizationIdWithLevel(organizationId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public PortPage<Team> findByOrganizationIdFiltered(UUID orgId, String search, UUID levelId, Boolean isExternal, PortPageable portPageable) {
        Specification<TeamJpaEntity> spec = Specification.where(TeamSpecification.withOrganizationId(orgId))
                .and(TeamSpecification.withNameContaining(search))
                .and(TeamSpecification.withLevelId(levelId))
                .and(TeamSpecification.withIsExternal(isExternal));
        Pageable springPageable = toSpringPageable(portPageable);
        var springPage = teamJpaRepository.findAll(spec, springPageable);
        var mappedContent = springPage.getContent().stream()
                .map(mapper::toDomain)
                .toList();
        return PortPage.<Team>builder()
                .content(mappedContent)
                .page(springPage.getNumber())
                .size(springPage.getSize())
                .totalElements(springPage.getTotalElements())
                .totalPages(springPage.getTotalPages())
                .hasNext(springPage.hasNext())
                .hasPrevious(springPage.hasPrevious())
                .build();
    }

    private static Pageable toSpringPageable(PortPageable portPageable) {
        if (Objects.isNull(portPageable) || !portPageable.isSorted()) {
            return PageRequest.of(portPageable.getPage(), portPageable.getSize());
        }
        Sort.Direction direction = portPageable.getSortDirection() == SortDirection.DESC
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(portPageable.getPage(), portPageable.getSize(),
                Sort.by(direction, portPageable.getSortField()));
    }

    @Override
    public long countByOrganizationId(UUID orgId) {
        return teamJpaRepository.countByOrganizationId(orgId);
    }

    @Override
    public long countByParentTeamId(UUID parentTeamId) {
        return teamJpaRepository.countByParentTeamId(parentTeamId);
    }

    @Override
    public long countByLevelId(UUID levelId) {
        return teamJpaRepository.countByLevelId(levelId);
    }
}
