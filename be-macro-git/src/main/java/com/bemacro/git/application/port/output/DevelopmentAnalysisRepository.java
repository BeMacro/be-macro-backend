package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for CodingAnalysis entity.
 *
 * @author Omer Karabas
 */
public interface DevelopmentAnalysisRepository {

    /**
     * Saves or updates a DevelopmentAnalysis.
     */
    DevelopmentAnalysis save(DevelopmentAnalysis analysis);

    /**
     * Finds by ID.
     */
    Optional<DevelopmentAnalysis> findById(UUID id);

    /**
     * Finds all analyses for a datasource.
     */
    List<DevelopmentAnalysis> findByDatasourceId(UUID datasourceId);

    /**
     * Finds all analyses with given status.
     */
    List<DevelopmentAnalysis> findByStatus(AnalysisStatus status);

    /**
     * Finds all active (not disabled) analyses.
     */
    List<DevelopmentAnalysis> findAllActive();

    /**
     * Finds analyses ready for sync (scheduler enabled, next sync time passed).
     */
    List<DevelopmentAnalysis> findReadyForSync(Instant now);

    /**
     * Finds analyses ready for reanalysis.
     */
    List<DevelopmentAnalysis> findReadyForReanalysis(Instant now);

    /**
     * Finds analyses stuck in RUNNING state since before the given threshold.
     * These are considered "stale" and should be reset.
     *
     * @param staleThreshold analyses with lastSyncAt before this are considered stale
     * @return list of stale RUNNING analyses
     */
    List<DevelopmentAnalysis> findStaleRunning(Instant staleThreshold);

    /**
     * Finds by repository full name.
     */
    Optional<DevelopmentAnalysis> findByRepositoryFullName(String repositoryFullName);

    /**
     * Finds analysis by datasource and repository full name (unique scope).
     */
    Optional<DevelopmentAnalysis> findByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName);

    /**
     * Checks if analysis exists for given datasource and repository.
     */
    boolean existsByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName);

    /**
     * Deletes an analysis by ID.
     */
    void deleteById(UUID id);

    /**
     * Counts analyses by status.
     */
    long countByStatus(AnalysisStatus status);

    /**
     * Finds all analyses.
     */
    List<DevelopmentAnalysis> findAll();
}
