package com.bemacro.specification.application.port.output;

import com.bemacro.specification.domain.entity.SpecificationItem;

import java.util.List;
import java.util.UUID;

public interface SpecificationItemRepository {

    List<SpecificationItem> findByAnalysisId(UUID analysisId);

    <S extends SpecificationItem> List<S> saveAll(Iterable<S> entities);

    void deleteByAnalysisId(UUID analysisId);
}
