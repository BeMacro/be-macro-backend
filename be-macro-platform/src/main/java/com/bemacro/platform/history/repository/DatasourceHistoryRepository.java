package com.bemacro.platform.history.repository;

import com.bemacro.platform.history.domain.entity.DatasourceHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DatasourceHistoryRepository extends JpaRepository<DatasourceHistory, UUID> {

    List<DatasourceHistory> findByDatasourceIdOrderByOccurredAtDesc(UUID datasourceId);

    Page<DatasourceHistory> findByDatasourceIdOrderByOccurredAtDesc(UUID datasourceId, Pageable pageable);
}
