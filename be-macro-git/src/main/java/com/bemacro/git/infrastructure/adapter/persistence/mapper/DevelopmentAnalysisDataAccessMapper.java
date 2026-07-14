package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.DevelopmentAnalysisRuleConfig;
import com.bemacro.git.infrastructure.adapter.persistence.entity.DevelopmentAnalysisJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.DevelopmentAnalysisRuleConfigJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.UUID;

/**
 * MapStruct mapper for DevelopmentAnalysis domain entity <-> JPA entity conversion.
 * Handles nested embedded objects (settings, exclusionConfig, schedulerConfig).
 *
 * @author Ömer Karabaş
 */
@Mapper(componentModel = "spring")
public interface DevelopmentAnalysisDataAccessMapper {

    /**
     * Converts domain entity to JPA entity for persistence.
     * Nested objects (settings, exclusionConfig, schedulerConfig) are mapped automatically
     * via JSONB converters.
     */
    @Mapping(target = "id", source = "id")
    @Mapping(target = "datasourceId", source = "datasourceId")
    @Mapping(target = "name", source = "name")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "platform", source = "platform")
    @Mapping(target = "organization", source = "organization")
    @Mapping(target = "repositoryFullName", source = "repositoryFullName")
    @Mapping(target = "repositoryUrl", source = "repositoryUrl")
    @Mapping(target = "sourceDisplays", source = "sourceDisplays")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "settings", source = "settings")
    @Mapping(target = "exclusionConfig", source = "exclusionConfig")
    @Mapping(target = "schedulerConfig", source = "schedulerConfig")
    @Mapping(target = "lastSyncAt", source = "lastSyncAt")
    @Mapping(target = "lastReanalysisAt", source = "lastReanalysisAt")
    @Mapping(target = "nextSyncAt", source = "nextSyncAt")
    @Mapping(target = "totalCommits", source = "totalCommits")
    @Mapping(target = "totalPullRequests", source = "totalPullRequests")
    @Mapping(target = "lastError", source = "lastError")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedAt", source = "updatedAt")
    @Mapping(target = "createdBy", source = "createdBy")
    DevelopmentAnalysisJpaEntity toJpaEntity(DevelopmentAnalysis domain);

    /**
     * Converts JPA entity to domain entity.
     * Nested objects are mapped via JSONB converters.
     */
    @Mapping(target = "id", source = "id")
    @Mapping(target = "datasourceId", source = "datasourceId")
    @Mapping(target = "name", source = "name")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "platform", source = "platform")
    @Mapping(target = "organization", source = "organization")
    @Mapping(target = "repositoryFullName", source = "repositoryFullName")
    @Mapping(target = "repositoryUrl", source = "repositoryUrl")
    @Mapping(target = "sourceDisplays", source = "sourceDisplays")
    @Mapping(target = "status", source = "status")
    @Mapping(target = "settings", source = "settings")
    @Mapping(target = "exclusionConfig", source = "exclusionConfig")
    @Mapping(target = "schedulerConfig", source = "schedulerConfig")
    @Mapping(target = "lastSyncAt", source = "lastSyncAt")
    @Mapping(target = "lastReanalysisAt", source = "lastReanalysisAt")
    @Mapping(target = "nextSyncAt", source = "nextSyncAt")
    @Mapping(target = "totalCommits", source = "totalCommits")
    @Mapping(target = "totalPullRequests", source = "totalPullRequests")
    @Mapping(target = "lastError", source = "lastError")
    @Mapping(target = "createdAt", source = "createdAt")
    @Mapping(target = "updatedAt", source = "updatedAt")
    @Mapping(target = "createdBy", source = "createdBy")
    DevelopmentAnalysis toDomain(DevelopmentAnalysisJpaEntity entity);

    /**
     * Updates existing JPA entity with domain values.
     * Used for updates to preserve ID and timestamps.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "settings", source = "settings")
    @Mapping(target = "exclusionConfig", source = "exclusionConfig")
    @Mapping(target = "schedulerConfig", source = "schedulerConfig")
    void updateJpaEntityFromDomain(DevelopmentAnalysis domain, @MappingTarget DevelopmentAnalysisJpaEntity entity);

    /**
     * Converts domain RuleConfig to JPA RuleConfig entity.
     */
    @Mapping(target = "id", source = "id")
    @Mapping(target = "developmentAnalysis", ignore = true)
    @Mapping(target = "ruleCode", source = "ruleCode")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "threshold", source = "threshold")
    @Mapping(target = "warningThreshold", source = "warningThreshold")
    @Mapping(target = "criticalThreshold", source = "criticalThreshold")
    DevelopmentAnalysisRuleConfigJpaEntity toJpaEntity(DevelopmentAnalysisRuleConfig domain);

    /**
     * Converts JPA RuleConfig entity to domain RuleConfig.
     */
    @Mapping(target = "id", source = "id")
    @Mapping(target = "ruleCode", source = "ruleCode")
    @Mapping(target = "enabled", source = "enabled")
    @Mapping(target = "threshold", source = "threshold")
    @Mapping(target = "warningThreshold", source = "warningThreshold")
    @Mapping(target = "criticalThreshold", source = "criticalThreshold")
    DevelopmentAnalysisRuleConfig toDomain(DevelopmentAnalysisRuleConfigJpaEntity entity);

    /**
     * Sets the analysis reference on the JPA entity after creation.
     * Called after saving the analysis entity to set the FK.
     */
    default void setAnalysisReference(DevelopmentAnalysisRuleConfigJpaEntity configEntity, DevelopmentAnalysisJpaEntity analysisEntity) {
        if (configEntity != null && analysisEntity != null) {
            configEntity.setDevelopmentAnalysis(analysisEntity);
        }
    }
}