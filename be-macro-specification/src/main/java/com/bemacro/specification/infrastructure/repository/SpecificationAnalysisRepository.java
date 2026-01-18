package com.bemacro.specification.infrastructure.repository;

import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for SpecificationAnalysis entities.
 */
@Repository
public interface SpecificationAnalysisRepository extends JpaRepository<SpecificationAnalysis, UUID> {

    List<SpecificationAnalysis> findByDatasourceId(UUID datasourceId);
}
