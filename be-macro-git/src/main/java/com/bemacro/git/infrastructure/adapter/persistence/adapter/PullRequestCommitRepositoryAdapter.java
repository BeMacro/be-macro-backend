package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.PullRequestCommitRepository;
import com.bemacro.git.domain.entity.PullRequestCommit;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.PullRequestCommitDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.PullRequestCommitJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Repository adapter for PullRequestCommit junction entity.
 * Implements the output port using JPA.
 *
 * @author Ömer Karabaş
 */
@Component
@RequiredArgsConstructor
public class PullRequestCommitRepositoryAdapter implements PullRequestCommitRepository {

    private final PullRequestCommitJpaRepository jpaRepository;
    private final PullRequestCommitDataAccessMapper mapper;

    @Override
    public PullRequestCommit save(PullRequestCommit relationship) {
        var entity = mapper.toEntity(relationship);
        var savedEntity = jpaRepository.save(entity);
        return mapper.toDomain(savedEntity);
    }

    @Override
    public List<PullRequestCommit> saveAll(List<PullRequestCommit> relationships) {
        var entities = relationships.stream()
                .map(mapper::toEntity)
                .collect(Collectors.toList());
        var savedEntities = jpaRepository.saveAll(entities);
        return savedEntities.stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<PullRequestCommit> findByPrIdOrderByOrderIndexAsc(UUID prId) {
        return jpaRepository.findByPrIdOrderByOrderIndexAsc(prId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteByPrId(UUID prId) {
        jpaRepository.deleteByPrId(prId);
    }

    @Override
    public long countByPrId(UUID prId) {
        return jpaRepository.countByPrId(prId);
    }
}
