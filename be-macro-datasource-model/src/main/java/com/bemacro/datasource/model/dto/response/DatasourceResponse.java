package com.bemacro.datasource.model.dto.response;

import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.IntegrationType;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
@Builder
public class DatasourceResponse {
    UUID id;
    String name;
    IntegrationType integrationType;
    String url;
    String description;
    DatasourceStatus status;
    Instant lastSyncAt;
    Instant createdAt;
    Instant updatedAt;
}
