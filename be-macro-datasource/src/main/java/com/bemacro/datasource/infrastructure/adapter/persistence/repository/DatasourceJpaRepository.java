package com.bemacro.datasource.infrastructure.adapter.persistence.repository;

import com.bemacro.datasource.infrastructure.adapter.persistence.entity.DatasourceJpaEntity;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.SCMType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DatasourceJpaRepository extends JpaRepository<DatasourceJpaEntity, UUID> {

    List<DatasourceJpaEntity> findAllByStatus(DatasourceStatus status);

    boolean existsByName(String name);

    List<DatasourceJpaEntity> findAllByScmTypeIn(Collection<SCMType> scmTypes);
}