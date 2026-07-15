package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamGroupMemberJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TeamGroupMemberJpaRepository extends JpaRepository<TeamGroupMemberJpaEntity, UUID> {

    List<TeamGroupMemberJpaEntity> findByGroupId(UUID groupId);

    List<TeamGroupMemberJpaEntity> findByTeamId(UUID teamId);

    void deleteByGroupIdAndTeamId(UUID groupId, UUID teamId);
}
