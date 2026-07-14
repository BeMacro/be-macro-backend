package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.domain.enums.TeamRole;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMembershipJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamMembershipJpaRepository extends JpaRepository<TeamMembershipJpaEntity, UUID> {

    Optional<TeamMembershipJpaEntity> findByTeamIdAndUserId(UUID teamId, UUID userId);

    List<TeamMembershipJpaEntity> findByTeamId(UUID teamId);

    List<TeamMembershipJpaEntity> findByUserId(UUID userId);

    List<TeamMembershipJpaEntity> findByTeamIdAndRole(UUID teamId, TeamRole role);

    void deleteByTeamIdAndUserId(UUID teamId, UUID userId);

    boolean existsByTeamIdAndUserId(UUID teamId, UUID userId);
}
