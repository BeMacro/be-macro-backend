package com.bemacro.platform.sync.repository;

import com.bemacro.platform.history.domain.enums.HistoryStatus;
import com.bemacro.platform.sync.domain.entity.SyncJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SyncJobRepository extends JpaRepository<SyncJob, UUID> {

    List<SyncJob> findByDatasourceIdOrderByStartedAtDesc(UUID datasourceId);

    List<SyncJob> findByStatus(HistoryStatus status);
}
