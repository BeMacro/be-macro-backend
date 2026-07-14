package com.bemacro.datasource.infrastructure.adapter.messaging;

import com.bemacro.datasource.application.port.output.DatasourceRelationRepository;
import com.bemacro.datasource.domain.entity.DatasourceRelation;
import com.bemacro.datasource.model.event.analysis.AnalysisCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AnalysisEventListener {

    private final DatasourceRelationRepository relationRepository;

    @EventListener
    public void handleAnalysisCreated(AnalysisCreatedEvent event) {
        log.info("Handling AnalysisCreatedEvent for analysis: {}", event.getAnalysisId());

        DatasourceRelation relation = new DatasourceRelation();
        relation.setDatasourceId(event.getDatasourceId());
        relation.setRelatedEntityId(event.getAnalysisId());
        relation.setRelatedEntityType("Analysis"); // Hardcoded for now, or match event type
        // relation.setRelatedEntityName(event.getAnalysisName()); // If I added this
        // field to entity

        relationRepository.save(relation);
        log.info("Saved DatasourceRelation for analysis: {}", event.getAnalysisId());
    }
}
