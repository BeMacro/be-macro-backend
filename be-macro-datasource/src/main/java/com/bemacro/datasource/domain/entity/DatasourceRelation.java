package com.bemacro.datasource.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class DatasourceRelation {

    private UUID id;
    private Instant createdAt;
    private Instant lastModifiedAt;
    private Long version;

    private UUID datasourceId;

    private UUID relatedEntityId;

    private String relatedEntityType;
}