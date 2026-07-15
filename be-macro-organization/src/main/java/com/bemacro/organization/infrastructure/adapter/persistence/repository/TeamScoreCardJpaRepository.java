package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamScoreCardJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamScoreCardJpaRepository extends JpaRepository<TeamScoreCardJpaEntity, UUID>, JpaSpecificationExecutor<TeamScoreCardJpaEntity> {

    Optional<TeamScoreCardJpaEntity> findByTeamId(UUID teamId);

    void deleteByTeamId(UUID teamId);
}
