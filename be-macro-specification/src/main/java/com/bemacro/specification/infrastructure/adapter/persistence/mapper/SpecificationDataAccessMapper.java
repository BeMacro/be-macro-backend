package com.bemacro.specification.infrastructure.adapter.persistence.mapper;

import com.bemacro.specification.domain.entity.DefectConfig;
import com.bemacro.specification.domain.entity.GlobalSpecificationSchedulerSettings;
import com.bemacro.specification.domain.entity.IssueTypeConfig;
import com.bemacro.specification.domain.entity.PhaseConfig;
import com.bemacro.specification.domain.entity.PolicyConfig;
import com.bemacro.specification.domain.entity.SchedulerConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.adapter.persistence.entity.GlobalSpecificationSchedulerSettingsJpaEntity;
import com.bemacro.specification.infrastructure.adapter.persistence.entity.PhaseConfigJpaEntity;
import com.bemacro.specification.infrastructure.adapter.persistence.entity.SpecificationAnalysisJpaEntity;
import com.bemacro.specification.infrastructure.adapter.persistence.entity.SpecificationItemJpaEntity;
import com.bemacro.specification.infrastructure.adapter.persistence.entity.embeddable.DefectConfigJpaEmbeddable;
import com.bemacro.specification.infrastructure.adapter.persistence.entity.embeddable.IssueTypeConfigJpaEmbeddable;
import com.bemacro.specification.infrastructure.adapter.persistence.entity.embeddable.PolicyConfigJpaEmbeddable;
import com.bemacro.specification.infrastructure.adapter.persistence.entity.embeddable.SchedulerConfigJpaEmbeddable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SpecificationDataAccessMapper {

    // ═══════════════════════════════════════════════════════════════
    // SpecificationAnalysis ↔ JPA
    // ═══════════════════════════════════════════════════════════════

    @Mapping(target = "phases", source = "phases")
    SpecificationAnalysisJpaEntity toJpaEntity(SpecificationAnalysis domain);

    @Mapping(target = "cachedBacklogPhases", ignore = true)
    @Mapping(target = "cachedTodoPhases", ignore = true)
    @Mapping(target = "cachedInProgressPhases", ignore = true)
    @Mapping(target = "phases", source = "phases")
    SpecificationAnalysis toDomain(SpecificationAnalysisJpaEntity entity);

    // ═══════════════════════════════════════════════════════════════
    // PhaseConfig ↔ JPA
    // ═══════════════════════════════════════════════════════════════

    PhaseConfigJpaEntity toJpaEntity(PhaseConfig domain);

    PhaseConfig toDomain(PhaseConfigJpaEntity entity);

    // ═══════════════════════════════════════════════════════════════
    // SpecificationItem ↔ JPA
    // ═══════════════════════════════════════════════════════════════

    SpecificationItemJpaEntity toJpaEntity(SpecificationItem domain);

    SpecificationItem toDomain(SpecificationItemJpaEntity entity);

    // ═══════════════════════════════════════════════════════════════
    // GlobalSpecificationSchedulerSettings ↔ JPA
    // ═══════════════════════════════════════════════════════════════

    GlobalSpecificationSchedulerSettingsJpaEntity toJpaEntity(GlobalSpecificationSchedulerSettings domain);

    GlobalSpecificationSchedulerSettings toDomain(GlobalSpecificationSchedulerSettingsJpaEntity entity);

    // ═══════════════════════════════════════════════════════════════
    // Domain Embeddable ↔ JPA Embeddable
    // ═══════════════════════════════════════════════════════════════

    DefectConfigJpaEmbeddable toJpaEmbeddable(DefectConfig domain);

    DefectConfig toDomain(DefectConfigJpaEmbeddable entity);

    IssueTypeConfigJpaEmbeddable toJpaEmbeddable(IssueTypeConfig domain);

    IssueTypeConfig toDomain(IssueTypeConfigJpaEmbeddable entity);

    PolicyConfigJpaEmbeddable toJpaEmbeddable(PolicyConfig domain);

    PolicyConfig toDomain(PolicyConfigJpaEmbeddable entity);

    SchedulerConfigJpaEmbeddable toJpaEmbeddable(SchedulerConfig domain);

    SchedulerConfig toDomain(SchedulerConfigJpaEmbeddable entity);
}

