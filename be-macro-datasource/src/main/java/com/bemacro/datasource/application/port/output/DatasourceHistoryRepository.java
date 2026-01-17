package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.domain.entity.DatasourceHistory;
import com.bemacro.datasource.model.dto.request.HistoryFilterRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Port for DatasourceHistory operations.
 * Decoupled from JPA.
 */
public interface DatasourceHistoryRepository {

        /**
         * Finds history records based on dynamic filter.
         */
        Page<DatasourceHistory> findHistory(UUID datasourceId, HistoryFilterRequest filter, Pageable pageable);

        /**
         * Counts runs since timestamp.
         */
        long countRunsSince(UUID datasourceId, Instant since);

        /**
         * Calculates average duration since timestamp.
         */
        Double getAvgDurationSince(UUID datasourceId, Instant since);

        /**
         * Counts by status since timestamp.
         */
        long countByStatusSince(UUID datasourceId, com.bemacro.datasource.model.enums.HistoryStatus status,
                        Instant since);

        /**
         * Gets all events for timeline.
         */
        List<DatasourceHistory> getTimelineEvents(UUID datasourceId);

        // Save/SaveAll are needed for logging
        DatasourceHistory save(DatasourceHistory history);
}
