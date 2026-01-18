package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * JPA Repository for GlobalAnalysisSettings entity.
 * This is a singleton table - only one row should exist.
 *
 * @author Omer Karabas
 */
@Repository
public interface GlobalAnalysisSettingsJpaRepository extends JpaRepository<GlobalAnalysisSettings, UUID> {

    /**
     * Finds the single global settings row.
     */
    @Query("SELECT g FROM GlobalAnalysisSettings g")
    Optional<GlobalAnalysisSettings> findSingleton();

    /**
     * Counts rows (should be 0 or 1).
     */
    @Query("SELECT COUNT(g) FROM GlobalAnalysisSettings g")
    long countRows();
}
