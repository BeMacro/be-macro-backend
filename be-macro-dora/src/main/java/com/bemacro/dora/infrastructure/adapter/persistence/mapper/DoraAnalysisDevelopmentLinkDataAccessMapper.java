package com.bemacro.dora.infrastructure.adapter.persistence.mapper;

import com.bemacro.dora.domain.entity.DoraAnalysisDevelopmentLink;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraAnalysisDevelopmentLinkJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper(componentModel = "spring")
public interface DoraAnalysisDevelopmentLinkDataAccessMapper {

    DoraAnalysisDevelopmentLinkDataAccessMapper INSTANCE = Mappers.getMapper(DoraAnalysisDevelopmentLinkDataAccessMapper.class);

    DoraAnalysisDevelopmentLink toDomainEntity(DoraAnalysisDevelopmentLinkJpaEntity entity);

    DoraAnalysisDevelopmentLinkJpaEntity toJpaEntity(DoraAnalysisDevelopmentLink domain);

    List<DoraAnalysisDevelopmentLink> toDomainList(List<DoraAnalysisDevelopmentLinkJpaEntity> entities);

    List<DoraAnalysisDevelopmentLinkJpaEntity> toJpaEntityList(List<DoraAnalysisDevelopmentLink> domains);
}