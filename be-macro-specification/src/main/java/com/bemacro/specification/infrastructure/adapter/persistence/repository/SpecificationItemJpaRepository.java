package com.bemacro.specification.infrastructure.adapter.persistence.repository;

import com.bemacro.specification.infrastructure.adapter.persistence.entity.SpecificationItemJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface SpecificationItemJpaRepository extends JpaRepository<SpecificationItemJpaEntity, UUID>, JpaSpecificationExecutor<SpecificationItemJpaEntity> {

    List<SpecificationItemJpaEntity> findByAnalysisId(UUID analysisId);

    void deleteByAnalysisId(UUID analysisId);
}
