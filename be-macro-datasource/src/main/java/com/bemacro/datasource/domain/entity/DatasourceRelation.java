package com.bemacro.datasource.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "datasource_relations")
@Getter
@Setter
public class DatasourceRelation extends BaseEntity {

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Column(name = "related_entity_id", nullable = false)
    private UUID relatedEntityId;

    @Column(name = "related_entity_type", nullable = false, length = 100)
    private String relatedEntityType;

}
