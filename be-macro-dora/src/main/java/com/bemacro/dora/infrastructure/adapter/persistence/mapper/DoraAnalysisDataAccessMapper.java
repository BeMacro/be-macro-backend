package com.bemacro.dora.infrastructure.adapter.persistence.mapper;

import com.bemacro.dora.domain.entity.DeploymentSyncState;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.entity.DoraAnalysisDevelopmentLink;
import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DeploymentSyncStateJpaEntity;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraAnalysisDevelopmentLinkJpaEntity;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraAnalysisJpaEntity;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraEnvironmentConfigJpaEntity;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraMetricSnapshotJpaEntity;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface DoraAnalysisDataAccessMapper {

    // ==================== DoraAnalysis ====================

    DoraAnalysis toDomain(DoraAnalysisJpaEntity entity);

    DoraAnalysisJpaEntity toJpaEntity(DoraAnalysis domain);

    List<DoraAnalysis> toDomainList(List<DoraAnalysisJpaEntity> entities);

    // ==================== DoraAnalysisDevelopmentLink ====================

    DoraAnalysisDevelopmentLink toLinkDomain(DoraAnalysisDevelopmentLinkJpaEntity entity);

    DoraAnalysisDevelopmentLinkJpaEntity toLinkJpaEntity(DoraAnalysisDevelopmentLink domain);

    // ==================== DoraEnvironmentConfig ====================

    DoraEnvironmentConfig toEnvConfigDomain(DoraEnvironmentConfigJpaEntity entity);

    DoraEnvironmentConfigJpaEntity toEnvConfigJpaEntity(DoraEnvironmentConfig domain);

    List<DoraEnvironmentConfig> toEnvConfigDomainList(List<DoraEnvironmentConfigJpaEntity> entities);

    // ==================== DeploymentSyncState ====================

    DeploymentSyncState toSyncStateDomain(DeploymentSyncStateJpaEntity entity);

    DeploymentSyncStateJpaEntity toSyncStateJpaEntity(DeploymentSyncState domain);

    // ==================== DoraMetricSnapshot ====================

    DoraMetricSnapshot toSnapshotDomain(DoraMetricSnapshotJpaEntity entity);

    DoraMetricSnapshotJpaEntity toSnapshotJpaEntity(DoraMetricSnapshot domain);

    List<DoraMetricSnapshot> toSnapshotDomainList(List<DoraMetricSnapshotJpaEntity> entities);
}
