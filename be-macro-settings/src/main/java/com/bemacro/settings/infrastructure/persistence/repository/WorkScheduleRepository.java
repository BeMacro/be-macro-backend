package com.bemacro.settings.infrastructure.persistence.repository;

import com.bemacro.settings.domain.entity.WorkScheduleConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkScheduleRepository extends JpaRepository<WorkScheduleConfig, UUID> {
    Optional<WorkScheduleConfig> findByContextName(String contextName);
}
