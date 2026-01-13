package com.bemacro.platform.datasource.dto.response;

import com.bemacro.platform.datasource.domain.enums.DatasourceStatus;
import com.bemacro.platform.datasource.domain.enums.SCMType;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
@Builder
public class DatasourceResponse {
    UUID id;
    String name;
    SCMType scmType;
    String connectionUrl;
    DatasourceStatus status;
    boolean defaultDatasource;
    Instant lastSyncAt;
    Instant createdAt;
    Instant lastModifiedAt;
    String createdBy;
}
