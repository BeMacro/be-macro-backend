package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.organization.application.port.output.TeamMembershipRepository;
import com.bemacro.organization.domain.entity.TeamMembership;
import com.bemacro.organization.domain.enums.TeamRole;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMembershipJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.UserJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.TeamMembershipJpaRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TeamMembershipPersistenceAdapter implements TeamMembershipRepository {

    private final TeamMembershipJpaRepository jpaRepository;
    private final OrganizationDataAccessMapper mapper;
    private final EntityManager entityManager;

    @Override
    public TeamMembership save(TeamMembership membership) {
        TeamMembershipJpaEntity jpaEntity = membership.getId() != null
            ? jpaRepository.getReferenceById(membership.getId())
            : new TeamMembershipJpaEntity();
        mapper.updateJpaEntityFromDomain(membership, jpaEntity);
        if (membership.getTeam() != null) {
            jpaEntity.setTeam(entityManager.getReference(TeamJpaEntity.class, membership.getTeam().getId()));
        }
        if (membership.getUser() != null) {
            jpaEntity.setUser(entityManager.getReference(UserJpaEntity.class, membership.getUser().getId()));
        }
        TeamMembershipJpaEntity saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<TeamMembership> findByTeamIdAndUserId(UUID teamId, UUID userId) {
        return jpaRepository.findByTeamIdAndUserId(teamId, userId).map(mapper::toDomain);
    }

    @Override
    public List<TeamMembership> findByTeamId(UUID teamId) {
        return jpaRepository.findByTeamId(teamId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<TeamMembership> findByUserId(UUID userId) {
        return jpaRepository.findByUserId(userId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<TeamMembership> findLeadsByTeamId(UUID teamId) {
        return jpaRepository.findByTeamIdAndRole(teamId, TeamRole.LEAD).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteByTeamIdAndUserId(UUID teamId, UUID userId) {
        jpaRepository.deleteByTeamIdAndUserId(teamId, userId);
    }

    @Override
    public boolean existsByTeamIdAndUserId(UUID teamId, UUID userId) {
        return jpaRepository.existsByTeamIdAndUserId(teamId, userId);
    }
}
