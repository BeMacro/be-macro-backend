package com.bemacro.datasource.presentation.mapper;

import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;
import org.springframework.stereotype.Component;

@Component
public class DatasourceMapper {

    public Datasource toEntity(CreateDatasourceRequest request) {
        if (request == null) {
            return null;
        }
        Datasource datasource = new Datasource();
        datasource.setName(request.getName());
        datasource.setIntegrationType(request.getIntegrationType());
        datasource.setDescription(request.getDescription());
        return datasource;
    }

    public DatasourceResponse toResponse(Datasource datasource) {
        if (datasource == null) {
            return null;
        }

        String url = null;
        if (datasource.getUrl() != null) {
            url = datasource.getUrl().getValue();
        }

        return DatasourceResponse.builder()
                .id(datasource.getId())
                .name(datasource.getName())
                .integrationType(datasource.getIntegrationType())
                .url(url)
                .description(datasource.getDescription())
                .status(datasource.getStatus())
                .lastSyncAt(datasource.getLastSyncAt())
                .createdAt(datasource.getCreatedAt())
                .updatedAt(datasource.getLastModifiedAt()) // Mapped from lastModifiedAt to updatedAt
                .build();
    }
}
