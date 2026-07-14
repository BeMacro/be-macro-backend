package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.model.enums.SCMType;

import java.util.Map;
import java.util.UUID;

public interface DatasourceQueryPort {

    SCMType getScmType(UUID datasourceId);

    String getToken(UUID datasourceId);

    Map<String, String> getCredentials(UUID datasourceId);

    String getUrl(UUID datasourceId);
}
