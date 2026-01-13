package com.bemacro.datasource.model.dto.response;

import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.SCMType;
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
    String url;
    String description;
    DatasourceStatus status;
    Instant lastSyncAt;
    Instant createdAt;
    Instant updatedAt;
}
