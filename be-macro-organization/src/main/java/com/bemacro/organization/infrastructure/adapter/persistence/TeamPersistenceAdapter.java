package com.bemacro.organization.infrastructure.adapter.persistence;

import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationLevel;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamAncestor;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TeamPersistenceAdapter implements TeamRepository {

    private final TeamJpaRepository teamJpaRepository;
    private final TeamAncestorJpaRepository ancestorJpaRepository;
    private final EntityManager entityManager;

    @Override
    public Organization getOrganizationReference(UUID id) {
        return entityManager.getReference(Organization.class, id);
    }

    @Override
    public OrganizationLevel getLevelReference(UUID id) {
        return entityManager.getReference(OrganizationLevel.class, id);
    }

    @Override
    public Team getTeamReference(UUID id) {
        return entityManager.getReference(Team.class, id);
    }

    @Override
    public Team save(Team team) {
        return teamJpaRepository.save(team);
    }

    @Override
    public Optional<Team> findById(UUID id) {
        return teamJpaRepository.findById(id);
    }

    @Override
    public List<Team> findByOrganizationId(UUID orgId) {
        return teamJpaRepository.findByOrganizationId(orgId);
    }

    @Override
    public List<Team> findByParentTeamId(UUID parentTeamId) {
        return teamJpaRepository.findByParentTeamId(parentTeamId);
    }

    @Override
    public List<Team> findRootTeamsByOrganizationId(UUID orgId) {
        return teamJpaRepository.findRootTeamsByOrganizationId(orgId);
    }

    @Override
    public void deleteById(UUID id) {
        teamJpaRepository.deleteById(id);
    }

    @Override
    public void saveAncestors(List<TeamAncestor> ancestors) {
        ancestorJpaRepository.saveAll(ancestors);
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
        return teamJpaRepository.findByOrganizationIdWithLevel(organizationId);
    }

    @Override
    public Page<Team> findByOrganizationIdFiltered(UUID orgId, String search, UUID levelId, Boolean isExternal, Pageable pageable) {
        Specification<Team> spec = Specification.where(TeamSpecification.withOrganizationId(orgId))
                .and(TeamSpecification.withNameContaining(search))
                .and(TeamSpecification.withLevelId(levelId))
                .and(TeamSpecification.withIsExternal(isExternal));
        return teamJpaRepository.findAll(spec, pageable);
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
