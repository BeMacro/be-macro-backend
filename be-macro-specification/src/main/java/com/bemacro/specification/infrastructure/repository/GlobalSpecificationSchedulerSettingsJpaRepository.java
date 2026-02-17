package com.bemacro.specification.infrastructure.repository;

import com.bemacro.specification.domain.entity.GlobalSpecificationSchedulerSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * JPA Repository for GlobalSpecificationSchedulerSettings.
 *
 * @author Omer Karabas
 */
@Repository
public interface GlobalSpecificationSchedulerSettingsJpaRepository 
        extends JpaRepository<GlobalSpecificationSchedulerSettings, UUID> {
}
