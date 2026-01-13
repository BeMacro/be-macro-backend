package com.bemacro.platform.datasource.mapper;

import com.bemacro.domain.valueobject.Url;
import com.bemacro.platform.datasource.domain.entity.Datasource;
import com.bemacro.platform.datasource.dto.request.CreateDatasourceRequest;
import com.bemacro.platform.datasource.dto.response.DatasourceResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface DatasourceMapper {

    @Mapping(target = "connectionUrl", source = "connectionUrl", qualifiedByName = "stringToUrl")
    @Mapping(target = "status", constant = "ACTIVE")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "credentialsJson", ignore = true) // Handled manually
    @Mapping(target = "lastSyncAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    Datasource toEntity(CreateDatasourceRequest request);

    @Mapping(target = "connectionUrl", source = "connectionUrl.value")
    DatasourceResponse toResponse(Datasource datasource);

    @Named("stringToUrl")
    default Url stringToUrl(String url) {
        return Url.of(url);
    }
}
