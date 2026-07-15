package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.organization.application.port.output.TeamGroupRepository;
import com.bemacro.organization.domain.entity.TeamGroup;
import com.bemacro.organization.domain.entity.TeamGroupMember;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamGroupJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamGroupMemberJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.TeamGroupJpaRepository;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.TeamGroupMemberJpaRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TeamGroupPersistenceAdapter implements TeamGroupRepository {

    private final TeamGroupJpaRepository jpaRepository;
    private final TeamGroupMemberJpaRepository memberJpaRepository;
    private final OrganizationDataAccessMapper mapper;
    private final EntityManager entityManager;

    @Override
    public TeamGroup save(TeamGroup group) {
        return mapper.toDomain(jpaRepository.save(mapper.toJpaEntity(group)));
    }

    @Override
    public Optional<TeamGroup> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<TeamGroup> findByOrganizationId(UUID organizationId) {
        return jpaRepository.findByOrganizationId(organizationId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public TeamGroupMember addMember(UUID groupId, UUID teamId) {
        TeamGroupMemberJpaEntity member = new TeamGroupMemberJpaEntity();
        member.setGroup(entityManager.getReference(TeamGroupJpaEntity.class, groupId));
        member.setTeam(entityManager.getReference(TeamJpaEntity.class, teamId));
        return mapper.toDomain(memberJpaRepository.save(member));
    }

    @Override
    public void removeMember(UUID groupId, UUID teamId) {
        memberJpaRepository.deleteByGroupIdAndTeamId(groupId, teamId);
    }

    @Override
    public List<TeamGroupMember> findMembersByGroupId(UUID groupId) {
        return memberJpaRepository.findByGroupId(groupId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<TeamGroup> findByTeamId(UUID teamId) {
        return memberJpaRepository.findByTeamId(teamId).stream()
                .map(m -> mapper.toDomain(m.getGroup()))
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
