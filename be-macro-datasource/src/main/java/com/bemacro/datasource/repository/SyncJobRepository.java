package com.bemacro.datasource.repository;

import com.bemacro.datasource.domain.entity.SyncJob;
import com.bemacro.datasource.model.enums.HistoryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SyncJobRepository extends JpaRepository<SyncJob, UUID> {

    List<SyncJob> findByDatasourceIdOrderByStartedAtDesc(UUID datasourceId);

    List<SyncJob> findByStatus(HistoryStatus status);
}
