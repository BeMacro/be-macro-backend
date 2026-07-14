package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.domain.entity.DatasourceRelation;

import java.util.List;
import java.util.UUID;

public interface DatasourceRelationRepository {

    List<DatasourceRelation> findAllByDatasourceId(UUID datasourceId);

    DatasourceRelation save(DatasourceRelation relation);

    void deleteByDatasourceId(UUID datasourceId);
}