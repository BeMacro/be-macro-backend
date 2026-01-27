package com.bemacro.server.adapter;

import com.bemacro.ai.application.port.output.AiDatasourcePort;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.enums.IntegrationType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AiDatasourceAdapter implements AiDatasourcePort {

    private final DatasourceService datasourceService;

    @Override
    public IntegrationType getIntegrationType(UUID datasourceId) {
        Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
        return datasource.getIntegrationType();
    }

    @Override
    public String getToken(UUID datasourceId) {
        return datasourceService.getToken(datasourceId);
    }
}
