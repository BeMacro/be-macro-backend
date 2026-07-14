package com.bemacro.datasource.infrastructure.adapter.persistence.repository;

import com.bemacro.datasource.infrastructure.adapter.persistence.entity.DatasourceRelationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DatasourceRelationJpaRepository extends JpaRepository<DatasourceRelationJpaEntity, UUID> {
    List<DatasourceRelationJpaEntity> findAllByDatasourceId(UUID datasourceId);

    void deleteAllByDatasourceId(UUID datasourceId);
}