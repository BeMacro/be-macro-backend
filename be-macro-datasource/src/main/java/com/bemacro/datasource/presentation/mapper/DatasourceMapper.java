package com.bemacro.datasource.presentation.mapper;

import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DatasourceMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "lastModifiedBy", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "deletedAt", ignore = true)
    @Mapping(target = "deletedBy", ignore = true)
    @Mapping(target = "deletedByUserId", ignore = true)
    @Mapping(target = "credentialsJson", ignore = true)
    @Mapping(target = "lastSyncAt", ignore = true)
    @Mapping(target = "addonId", ignore = true)
    @Mapping(target = "url", ignore = true)
    @Mapping(target = "status", ignore = true)
    Datasource toEntity(CreateDatasourceRequest request);

    @Mapping(source = "url.value", target = "url")
    @Mapping(source = "lastModifiedAt", target = "updatedAt")
    DatasourceResponse toResponse(Datasource datasource);
}
