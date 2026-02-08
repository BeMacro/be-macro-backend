package com.bemacro.specification.infrastructure.repository;

import com.bemacro.specification.domain.entity.SpecificationItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SpecificationItemRepository extends JpaRepository<SpecificationItem, UUID>, JpaSpecificationExecutor<SpecificationItem> {

    List<SpecificationItem> findByAnalysisId(UUID analysisId);

    void deleteByAnalysisId(UUID analysisId);
}
