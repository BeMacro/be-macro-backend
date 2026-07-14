package com.bemacro.settings.infrastructure.adapter.persistence.repository;

import com.bemacro.settings.infrastructure.adapter.persistence.entity.WorkScheduleConfigJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WorkScheduleConfigJpaRepository extends JpaRepository<WorkScheduleConfigJpaEntity, UUID> {
    Optional<WorkScheduleConfigJpaEntity> findByContextName(String contextName);
}
