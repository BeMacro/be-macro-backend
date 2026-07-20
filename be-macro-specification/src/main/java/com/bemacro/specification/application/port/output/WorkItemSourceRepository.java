package com.bemacro.specification.application.port.output;

import com.bemacro.domain.entity.WorkItemSource;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkItemSourceRepository {

    WorkItemSource save(WorkItemSource source);

    List<WorkItemSource> saveAll(List<WorkItemSource> sources);

    Optional<WorkItemSource> findById(UUID id);

    Optional<WorkItemSource> findByDatasourceIdAndExternalId(UUID datasourceId, String externalId);

    /**
     * Batch lookup, used during sync to avoid one query per item in the incoming batch.
     */
    List<WorkItemSource> findByDatasourceIdAndExternalIdIn(UUID datasourceId, Collection<String> externalIds);

    List<WorkItemSource> findByDatasourceId(UUID datasourceId);

    Iterable<WorkItemSource> findDirtyItemsByDatasource(UUID datasourceId);

    void markAllClean(List<UUID> ids);

    Optional<Instant> findLatestSourceUpdate(UUID datasourceId);
}
