package com.bemacro.specification.infrastructure.adapter.persistence.adapter;

import com.bemacro.specification.application.port.output.SpecificationItemRepository;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.adapter.persistence.mapper.SpecificationDataAccessMapper;
import com.bemacro.specification.infrastructure.adapter.persistence.repository.SpecificationItemJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SpecificationItemRepositoryAdapter implements SpecificationItemRepository {

    private final SpecificationItemJpaRepository jpaRepository;
    private final SpecificationDataAccessMapper mapper;

    @Override
    public List<SpecificationItem> findByAnalysisId(UUID analysisId) {
        return jpaRepository.findByAnalysisId(analysisId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public <S extends SpecificationItem> List<S> saveAll(Iterable<S> entities) {
        var jpaEntities = ((List<SpecificationItem>) entities).stream()
                .map(mapper::toJpaEntity)
                .toList();
        jpaRepository.saveAll(jpaEntities);
        return (List<S>) entities;
    }

    @Override
    public void deleteByAnalysisId(UUID analysisId) {
        jpaRepository.deleteByAnalysisId(analysisId);
    }
}
