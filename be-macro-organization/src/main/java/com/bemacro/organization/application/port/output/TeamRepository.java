package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.Team;
import com.bemacro.organization.domain.entity.TeamAncestor;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface TeamRepository {
    
    Team save(Team team);
    
    Optional<Team> findById(UUID id);
    
    List<Team> findByOrganizationId(UUID orgId);
    
    List<Team> findByParentTeamId(UUID parentTeamId);
    
    List<Team> findRootTeamsByOrganizationId(UUID orgId);
    
    void deleteById(UUID id);
    
    void saveAncestors(List<TeamAncestor> ancestors);
    
    Set<UUID> findDescendantTeamIds(UUID teamId);
    
    Set<UUID> findAncestorTeamIds(UUID teamId);
    
    long countByOrganizationId(UUID orgId);
    
    long countByParentTeamId(UUID parentTeamId);
    
    long countByLevelId(UUID levelId);
}
