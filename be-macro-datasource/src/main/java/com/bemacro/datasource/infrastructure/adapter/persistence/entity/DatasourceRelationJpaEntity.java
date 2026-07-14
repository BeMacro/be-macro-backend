package com.bemacro.datasource.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "datasource_relations")
public class DatasourceRelationJpaEntity extends BaseEntity {

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Column(name = "related_entity_id", nullable = false)
    private UUID relatedEntityId;

    @Column(name = "related_entity_type", nullable = false, length = 100)
    private String relatedEntityType;

    // Getters and Setters
    public UUID getDatasourceId() {
        return datasourceId;
    }

    public void setDatasourceId(UUID datasourceId) {
        this.datasourceId = datasourceId;
    }

    public UUID getRelatedEntityId() {
        return relatedEntityId;
    }

    public void setRelatedEntityId(UUID relatedEntityId) {
        this.relatedEntityId = relatedEntityId;
    }

    public String getRelatedEntityType() {
        return relatedEntityType;
    }

    public void setRelatedEntityType(String relatedEntityType) {
        this.relatedEntityType = relatedEntityType;
    }
}