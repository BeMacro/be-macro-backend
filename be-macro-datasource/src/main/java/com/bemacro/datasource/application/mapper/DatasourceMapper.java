package com.bemacro.datasource.application.mapper;

import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;

/**
 * Application-layer mapper contract between request/response DTOs and domain entity.
 * Infrastructure {@code DatasourceDataAccessMapper} implements this to also provide
 * JPA-entity mapping while keeping the application layer free of persistence concerns.
 */
public interface DatasourceMapper {

    Datasource toEntity(CreateDatasourceRequest request);

    DatasourceResponse toResponse(Datasource entity);
}