package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.PrBottleneck;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for PrBottleneck entity.
 *
 * @author Ömer Karabaş
 */
public interface PrBottleneckRepository {

    /**
     * Save a PR bottleneck.
     */
    PrBottleneck save(PrBottleneck bottleneck);

    /**
     * Save multiple PR bottlenecks.
     */
    List<PrBottleneck> saveAll(List<PrBottleneck> bottlenecks);

    /**
     * Find all bottlenecks for a specific PR.
     */
    List<PrBottleneck> findByPrId(UUID prId);

    /**
     * Find a specific bottleneck type for a PR.
     */
    Optional<PrBottleneck> findByPrIdAndBottleneckType(UUID prId, String bottleneckType);

    /**
     * Delete a specific bottleneck type for a PR.
     */
    void deleteByPrIdAndBottleneckType(UUID prId, String bottleneckType);

    /**
     * Delete all bottlenecks for a PR.
     */
    void deleteByPrId(UUID prId);

    /**
     * Delete all bottlenecks for the given development analysis (all PRs of that analysis).
     */
    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);

    /**
     * Find bottlenecks by analysis ID within a date range.
     */
    List<PrBottleneck> findByAnalysisIdAndDateRange(UUID analysisId, java.time.Instant startDate, java.time.Instant endDate);
}
