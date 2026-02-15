package com.bemacro.organization.infrastructure.adapter.persistence;

import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamAncestor;
import lombok.RequiredArgsConstructor;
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
