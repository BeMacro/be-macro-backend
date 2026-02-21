package com.bemacro.dora.infrastructure.adapter.persistence.repository;

import com.bemacro.dora.infrastructure.adapter.persistence.entity.DeploymentSyncStateJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeploymentSyncStateJpaRepository extends JpaRepository<DeploymentSyncStateJpaEntity, UUID> {

    Optional<DeploymentSyncStateJpaEntity> findByDoraAnalysisId(UUID doraAnalysisId);
}
