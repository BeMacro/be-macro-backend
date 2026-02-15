package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.domain.enums.TeamRole;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamMembershipRepository {
    
    TeamMembership save(TeamMembership membership);
    
    Optional<TeamMembership> findByTeamIdAndUserId(UUID teamId, UUID userId);
    
    List<TeamMembership> findByTeamId(UUID teamId);
    
    List<TeamMembership> findByUserId(UUID userId);
    
    List<TeamMembership> findLeadsByTeamId(UUID teamId);
    
    void deleteByTeamIdAndUserId(UUID teamId, UUID userId);
    
    boolean existsByTeamIdAndUserId(UUID teamId, UUID userId);
}
