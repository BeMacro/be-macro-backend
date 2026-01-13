package com.bemacro.datasource.repository;

import com.bemacro.datasource.domain.entity.DatasourceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DatasourceHistoryRepository extends JpaRepository<DatasourceHistory, UUID> {

    List<DatasourceHistory> findByDatasourceIdOrderByOccurredAtDesc(UUID datasourceId);

    List<DatasourceHistory> findByDatasourceIdAndEventTypeInOrderByOccurredAtDesc(UUID datasourceId,
            List<com.bemacro.datasource.model.enums.HistoryEventType> eventTypes);
}
