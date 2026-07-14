package com.bemacro.specification.application.port.output;

import com.bemacro.domain.entity.WorkItemSource;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkItemSourceRepository {

    WorkItemSource save(WorkItemSource source);

    Optional<WorkItemSource> findById(UUID id);

    Optional<WorkItemSource> findByDatasourceIdAndExternalId(UUID datasourceId, String externalId);

    List<WorkItemSource> findByDatasourceId(UUID datasourceId);

    Iterable<WorkItemSource> findDirtyItemsByDatasource(UUID datasourceId);

    void markAllClean(List<UUID> ids);

    Optional<Instant> findLatestSourceUpdate(UUID datasourceId);
}
