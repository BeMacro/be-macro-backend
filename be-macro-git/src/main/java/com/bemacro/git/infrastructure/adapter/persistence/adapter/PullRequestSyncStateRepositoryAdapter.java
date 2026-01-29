package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.PullRequestSyncStateRepository;
import com.bemacro.git.domain.entity.PullRequestSyncState;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestSyncStateJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.PullRequestDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.PullRequestSyncStateJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PullRequestSyncStateRepositoryAdapter implements PullRequestSyncStateRepository {

    private final PullRequestSyncStateJpaRepository repository;
    private final PullRequestDataAccessMapper mapper;

    @Override
    @Transactional
    public PullRequestSyncState save(PullRequestSyncState state) {
        PullRequestSyncStateJpaEntity entity = mapper.toEntity(state);
        PullRequestSyncStateJpaEntity saved = repository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<PullRequestSyncState> findByDevelopmentAnalysisId(UUID developmentAnalysisId) {
        return repository.findByDevelopmentAnalysisId(developmentAnalysisId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional
    public void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId) {
        repository.deleteByDevelopmentAnalysisId(developmentAnalysisId);
    }
}
