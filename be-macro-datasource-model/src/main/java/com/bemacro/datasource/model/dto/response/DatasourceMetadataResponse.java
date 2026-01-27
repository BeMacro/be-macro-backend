package com.bemacro.datasource.model.dto.response;

import com.bemacro.datasource.model.enums.IntegrationType;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class DatasourceMetadataResponse {
    IntegrationType integrationType;
}
