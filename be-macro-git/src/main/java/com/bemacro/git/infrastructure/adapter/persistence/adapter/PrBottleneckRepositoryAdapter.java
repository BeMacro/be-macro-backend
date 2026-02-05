package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.PrBottleneckRepository;
import com.bemacro.git.domain.entity.PrBottleneck;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.PrBottleneckDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.PrBottleneckJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Repository adapter for PrBottleneck entity.
 * Implements the output port using JPA.
 *
 * @author Ömer Karabaş
 */
@Component
@RequiredArgsConstructor
public class PrBottleneckRepositoryAdapter implements PrBottleneckRepository {

    private final PrBottleneckJpaRepository jpaRepository;
    private final PrBottleneckDataAccessMapper mapper;

    @Override
    public PrBottleneck save(PrBottleneck bottleneck) {
        var entity = mapper.toEntity(bottleneck);
        var savedEntity = jpaRepository.save(entity);
        return mapper.toDomain(savedEntity);
    }

    @Override
    public List<PrBottleneck> saveAll(List<PrBottleneck> bottlenecks) {
        var entities = bottlenecks.stream()
                .map(mapper::toEntity)
                .collect(Collectors.toList());
        var savedEntities = jpaRepository.saveAll(entities);
        return savedEntities.stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<PrBottleneck> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    public List<PrBottleneck> findByPrId(UUID prId) {
        return jpaRepository.findByPrId(prId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<PrBottleneck> findByPrIdAndBottleneckType(UUID prId, String bottleneckType) {
        return jpaRepository.findByPrIdAndBottleneckType(prId, bottleneckType)
                .map(mapper::toDomain);
    }

    @Override
    public void deleteByPrIdAndBottleneckType(UUID prId, String bottleneckType) {
        jpaRepository.deleteByPrIdAndBottleneckType(prId, bottleneckType);
    }

    @Override
    public void deleteByPrId(UUID prId) {
        jpaRepository.deleteByPrId(prId);
    }

    @Override
    public List<PrBottleneck> findByAnalysisIdAndDateRange(UUID analysisId, Instant startDate, Instant endDate) {
        return jpaRepository.findByAnalysisIdAndDateRange(analysisId, startDate, endDate).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public long countByAnalysisIdAndBottleneckType(UUID analysisId, String bottleneckType) {
        return jpaRepository.countByAnalysisIdAndBottleneckType(analysisId, bottleneckType);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
