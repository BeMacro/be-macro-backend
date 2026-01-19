package com.bemacro.specification.application.service;

import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.infrastructure.mapper.SpecificationAnalysisMapper;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.model.dto.SpecificationAnalysisRequest;
import com.bemacro.specification.model.dto.SpecificationAnalysisResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service for managing Specification Analysis configurations.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class SpecificationAnalysisService {

    private final SpecificationAnalysisRepository repository;
    private final SpecificationAnalysisMapper mapper;

    /**
     * Creates a new specification analysis.
     */
    public SpecificationAnalysisResponse createAnalysis(SpecificationAnalysisRequest request) {
        SpecificationAnalysis entity = mapper.toEntity(request);
        SpecificationAnalysis saved = repository.save(entity);
        return mapper.toResponse(saved);
    }

    /**
     * Updates an existing specification analysis.
     */
    public SpecificationAnalysisResponse updateAnalysis(UUID id, SpecificationAnalysisRequest request) {
        SpecificationAnalysis entity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("SpecificationAnalysis not found: " + id));

        // Clear existing collections before update
        entity.getReactionTimePhases().clear();
        entity.getCycleTimePhases().clear();
        entity.getDoneStatuses().clear();

        mapper.updateEntity(request, entity);
        SpecificationAnalysis saved = repository.save(entity);
        return mapper.toResponse(saved);
    }

    /**
     * Gets a specification analysis by ID.
     */
    @Transactional(readOnly = true)
    public SpecificationAnalysisResponse getAnalysis(UUID id) {
        SpecificationAnalysis entity = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("SpecificationAnalysis not found: " + id));
        return mapper.toResponse(entity);
    }

    /**
     * Deletes a specification analysis.
     */
    public void deleteAnalysis(UUID id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("SpecificationAnalysis not found: " + id);
        }
        repository.deleteById(id);
    }

    /**
     * Gets all specification analyses.
     */
    @Transactional(readOnly = true)
    public List<SpecificationAnalysisResponse> getAllAnalyses() {
        List<SpecificationAnalysis> entities = repository.findAll();
        return mapper.toResponseList(entities);
    }

    /**
     * Gets all specification analyses for a datasource.
     */
    @Transactional(readOnly = true)
    public List<SpecificationAnalysisResponse> getAnalysesByDatasource(UUID datasourceId) {
        List<SpecificationAnalysis> entities = repository.findByDatasourceId(datasourceId);
        return mapper.toResponseList(entities);
    }
}
