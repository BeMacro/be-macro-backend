package com.bemacro.organization.infrastructure.adapter.persistence;

import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.domain.enums.TeamRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamMembershipJpaRepository extends JpaRepository<TeamMembership, UUID> {
    
    Optional<TeamMembership> findByTeamIdAndUserId(UUID teamId, UUID userId);
    
    List<TeamMembership> findByTeamId(UUID teamId);
    
    List<TeamMembership> findByUserId(UUID userId);
    
    List<TeamMembership> findByTeamIdAndRole(UUID teamId, TeamRole role);
    
    void deleteByTeamIdAndUserId(UUID teamId, UUID userId);
    
    boolean existsByTeamIdAndUserId(UUID teamId, UUID userId);
}
