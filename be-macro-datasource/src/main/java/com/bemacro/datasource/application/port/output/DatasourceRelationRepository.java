package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.domain.entity.DatasourceRelation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DatasourceRelationRepository extends JpaRepository<DatasourceRelation, UUID> {
    List<DatasourceRelation> findAllByDatasourceId(UUID datasourceId);
}
