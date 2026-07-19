package com.bemacro.datasource.infrastructure.adapter.persistence.mapper;

import com.bemacro.datasource.application.mapper.DatasourceMapper;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.infrastructure.adapter.persistence.entity.DatasourceJpaEntity;
import com.bemacro.datasource.infrastructure.adapter.persistence.entity.embeddable.UrlJpaEmbeddable;
import com.bemacro.domain.valueobject.Url;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Objects;

@Mapper(componentModel = "spring")
public interface DatasourceDataAccessMapper extends DatasourceMapper {

    // Request DTO -> Domain Entity
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "url", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "addonId", ignore = true)
    @Mapping(target = "credentialsJson", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    Datasource toEntity(CreateDatasourceRequest request);

    // Domain Entity -> Response DTO
    @Mapping(target = "url", expression = "java(java.util.Objects.nonNull(entity.getUrl()) ? entity.getUrl().getValue() : null)")
    @Mapping(target = "updatedAt", source = "lastModifiedAt")
    DatasourceResponse toResponse(Datasource entity);

    // Domain Entity -> JPA Entity
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastModifiedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    DatasourceJpaEntity toJpaEntity(Datasource domain);

    // JPA Entity -> Domain Entity
    Datasource toDomain(DatasourceJpaEntity jpaEntity);

    // ═══════════════════════════════════════════════════════════════
    // Domain Embeddable ↔ JPA Embeddable
    // ═══════════════════════════════════════════════════════════════

    default UrlJpaEmbeddable toJpaEmbeddable(Url url) {
        if (Objects.isNull(url)) {
            return null;
        }
        return UrlJpaEmbeddable.of(url.getValue());
    }

    default Url toDomain(UrlJpaEmbeddable entity) {
        if (Objects.isNull(entity)) {
            return null;
        }
        return Url.of(entity.getValue());
    }
}

