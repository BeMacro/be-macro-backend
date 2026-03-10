package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.PrBottleneck;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PrBottleneckJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PrBottleneckDataAccessMapper {

    PrBottleneck toDomain(PrBottleneckJpaEntity entity);

    @Mapping(target = "id", expression = "java(domain.getId() != null ? domain.getId() : java.util.UUID.randomUUID())")
    PrBottleneckJpaEntity toEntity(PrBottleneck domain);
}
