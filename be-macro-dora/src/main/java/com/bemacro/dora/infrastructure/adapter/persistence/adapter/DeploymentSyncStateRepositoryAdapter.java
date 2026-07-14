package com.bemacro.dora.infrastructure.adapter.persistence.adapter;

import com.bemacro.dora.application.port.output.DeploymentSyncStateRepository;
import com.bemacro.dora.domain.entity.DeploymentSyncState;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DeploymentSyncStateJpaEntity;
import com.bemacro.dora.infrastructure.adapter.persistence.mapper.DeploymentSyncStateDataAccessMapper;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DeploymentSyncStateJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DeploymentSyncStateRepositoryAdapter implements DeploymentSyncStateRepository {

    private final DeploymentSyncStateJpaRepository jpaRepository;
    private final DeploymentSyncStateDataAccessMapper mapper;

    @Override
    public DeploymentSyncState save(DeploymentSyncState syncState) {
        DeploymentSyncStateJpaEntity entity = mapper.toJpaEntity(syncState);
        DeploymentSyncStateJpaEntity saved = jpaRepository.save(entity);
        return mapper.toDomainEntity(saved);
    }

    @Override
    public Optional<DeploymentSyncState> findByDoraAnalysisId(UUID doraAnalysisId) {
        return jpaRepository.findByDoraAnalysisId(doraAnalysisId)
                .map(mapper::toDomainEntity);
    }
}