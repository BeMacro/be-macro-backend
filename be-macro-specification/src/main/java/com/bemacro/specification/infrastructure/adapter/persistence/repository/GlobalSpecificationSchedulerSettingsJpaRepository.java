package com.bemacro.specification.infrastructure.adapter.persistence.repository;

import com.bemacro.specification.infrastructure.adapter.persistence.entity.GlobalSpecificationSchedulerSettingsJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GlobalSpecificationSchedulerSettingsJpaRepository
        extends JpaRepository<GlobalSpecificationSchedulerSettingsJpaEntity, UUID> {
}
