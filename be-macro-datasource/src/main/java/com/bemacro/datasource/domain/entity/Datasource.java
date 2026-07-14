package com.bemacro.datasource.domain.entity;

import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.domain.valueobject.Url;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class Datasource {

    private UUID id;
    private Instant createdAt;
    private Instant lastModifiedAt;
    private Long version;

    private String name;

    private SCMType scmType;

    private Url url;

    private String description;

    private DatasourceStatus status = DatasourceStatus.ACTIVE;

    private String credentialsJson;

    private Instant lastSyncAt;

    private String addonId;
}