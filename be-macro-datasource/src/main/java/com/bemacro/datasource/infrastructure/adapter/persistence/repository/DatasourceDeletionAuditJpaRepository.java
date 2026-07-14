package com.bemacro.datasource.infrastructure.adapter.persistence.repository;

import com.bemacro.datasource.infrastructure.adapter.persistence.entity.DatasourceDeletionAuditJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DatasourceDeletionAuditJpaRepository extends JpaRepository<DatasourceDeletionAuditJpaEntity, UUID> {
}