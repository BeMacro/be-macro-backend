package com.bemacro.dora.infrastructure.adapter.persistence.mapper;

import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.entity.DoraAnalysisDevelopmentLink;
import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.entity.DeploymentSyncState;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DoraAnalysisDataAccessMapper {

    // ==================== DoraAnalysis ====================

    public DoraAnalysisJpaEntity toJpaEntity(DoraAnalysis domain) {
        return DoraAnalysisJpaEntity.builder()
                .id(domain.getId())
                .cicdDatasourceId(domain.getCicdDatasourceId())
                .name(domain.getName())
                .description(domain.getDescription())
                .cicdPlatform(domain.getCicdPlatform())
                .projectIdentifier(domain.getProjectIdentifier())
                .status(domain.getStatus())
                .schedulerEnabled(domain.getSchedulerEnabled())
                .fetchIntervalMinutes(domain.getFetchIntervalMinutes())
                .nextSyncAt(domain.getNextSyncAt())
                .lastSyncAt(domain.getLastSyncAt())
                .lastError(domain.getLastError())
                .totalDeployments(domain.getTotalDeployments())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .createdBy(domain.getCreatedBy())
                .build();
    }

    public DoraAnalysis toDomain(DoraAnalysisJpaEntity jpa) {
        return DoraAnalysis.builder()
                .id(jpa.getId())
                .cicdDatasourceId(jpa.getCicdDatasourceId())
                .name(jpa.getName())
                .description(jpa.getDescription())
                .cicdPlatform(jpa.getCicdPlatform())
                .projectIdentifier(jpa.getProjectIdentifier())
                .status(jpa.getStatus())
                .schedulerEnabled(jpa.getSchedulerEnabled())
                .fetchIntervalMinutes(jpa.getFetchIntervalMinutes())
                .nextSyncAt(jpa.getNextSyncAt())
                .lastSyncAt(jpa.getLastSyncAt())
                .lastError(jpa.getLastError())
                .totalDeployments(jpa.getTotalDeployments())
                .createdAt(jpa.getCreatedAt())
                .updatedAt(jpa.getUpdatedAt())
                .createdBy(jpa.getCreatedBy())
                .build();
    }

    public List<DoraAnalysis> toDomainList(List<DoraAnalysisJpaEntity> jpaList) {
        return jpaList.stream().map(this::toDomain).toList();
    }

    // ==================== DoraAnalysisDevelopmentLink ====================

    public DoraAnalysisDevelopmentLinkJpaEntity toLinkJpaEntity(DoraAnalysisDevelopmentLink domain) {
        return DoraAnalysisDevelopmentLinkJpaEntity.builder()
                .id(domain.getId())
                .doraAnalysisId(domain.getDoraAnalysisId())
                .developmentAnalysisId(domain.getDevelopmentAnalysisId())
                .createdAt(domain.getCreatedAt())
                .build();
    }

    public DoraAnalysisDevelopmentLink toLinkDomain(DoraAnalysisDevelopmentLinkJpaEntity jpa) {
        return DoraAnalysisDevelopmentLink.builder()
                .id(jpa.getId())
                .doraAnalysisId(jpa.getDoraAnalysisId())
                .developmentAnalysisId(jpa.getDevelopmentAnalysisId())
                .createdAt(jpa.getCreatedAt())
                .build();
    }

    // ==================== DoraEnvironmentConfig ====================

    public DoraEnvironmentConfigJpaEntity toEnvConfigJpaEntity(DoraEnvironmentConfig domain) {
        return DoraEnvironmentConfigJpaEntity.builder()
                .id(domain.getId())
                .doraAnalysisId(domain.getDoraAnalysisId())
                .environmentName(domain.getEnvironmentName())
                .environmentType(domain.getEnvironmentType())
                .isProduction(domain.getIsProduction())
                .enabled(domain.getEnabled())
                .build();
    }

    public DoraEnvironmentConfig toEnvConfigDomain(DoraEnvironmentConfigJpaEntity jpa) {
        return DoraEnvironmentConfig.builder()
                .id(jpa.getId())
                .doraAnalysisId(jpa.getDoraAnalysisId())
                .environmentName(jpa.getEnvironmentName())
                .environmentType(jpa.getEnvironmentType())
                .isProduction(jpa.getIsProduction())
                .enabled(jpa.getEnabled())
                .build();
    }

    public List<DoraEnvironmentConfig> toEnvConfigDomainList(List<DoraEnvironmentConfigJpaEntity> jpaList) {
        return jpaList.stream().map(this::toEnvConfigDomain).toList();
    }

    // ==================== DeploymentSyncState ====================

    public DeploymentSyncState toSyncStateDomain(DeploymentSyncStateJpaEntity jpa) {
        return DeploymentSyncState.builder()
                .id(jpa.getId())
                .doraAnalysisId(jpa.getDoraAnalysisId())
                .lastSyncAt(jpa.getLastSyncAt())
                .lastDeploymentAt(jpa.getLastDeploymentAt())
                .status(jpa.getStatus())
                .lastError(jpa.getLastError())
                .lastSyncCount(jpa.getLastSyncCount())
                .build();
    }

    public DeploymentSyncStateJpaEntity toSyncStateJpaEntity(DeploymentSyncState domain) {
        return DeploymentSyncStateJpaEntity.builder()
                .id(domain.getId())
                .doraAnalysisId(domain.getDoraAnalysisId())
                .lastSyncAt(domain.getLastSyncAt())
                .lastDeploymentAt(domain.getLastDeploymentAt())
                .status(domain.getStatus())
                .lastError(domain.getLastError())
                .lastSyncCount(domain.getLastSyncCount())
                .build();
    }

    // ==================== DoraMetricSnapshot ====================

    public DoraMetricSnapshotJpaEntity toSnapshotJpaEntity(DoraMetricSnapshot domain) {
        return DoraMetricSnapshotJpaEntity.builder()
                .id(domain.getId())
                .doraAnalysisId(domain.getDoraAnalysisId())
                .periodStart(domain.getPeriodStart())
                .periodEnd(domain.getPeriodEnd())
                .deploymentCount(domain.getDeploymentCount())
                .deploymentFrequencyPerDay(domain.getDeploymentFrequencyPerDay())
                .dfLevel(domain.getDfLevel())
                .leadTimeMedianMinutes(domain.getLeadTimeMedianMinutes())
                .leadTimeMeanMinutes(domain.getLeadTimeMeanMinutes())
                .leadTimeP90Minutes(domain.getLeadTimeP90Minutes())
                .ltLevel(domain.getLtLevel())
                .totalDeploymentsInPeriod(domain.getTotalDeploymentsInPeriod())
                .failedDeploymentsInPeriod(domain.getFailedDeploymentsInPeriod())
                .changeFailureRatePercent(domain.getChangeFailureRatePercent())
                .cfrLevel(domain.getCfrLevel())
                .recoveryTimeMedianMinutes(domain.getRecoveryTimeMedianMinutes())
                .recoveryTimeMeanMinutes(domain.getRecoveryTimeMeanMinutes())
                .fdrtLevel(domain.getFdrtLevel())
                .overallLevel(domain.getOverallLevel())
                .calculatedAt(domain.getCalculatedAt())
                .build();
    }

    public DoraMetricSnapshot toSnapshotDomain(DoraMetricSnapshotJpaEntity jpa) {
        return DoraMetricSnapshot.builder()
                .id(jpa.getId())
                .doraAnalysisId(jpa.getDoraAnalysisId())
                .periodStart(jpa.getPeriodStart())
                .periodEnd(jpa.getPeriodEnd())
                .deploymentCount(jpa.getDeploymentCount())
                .deploymentFrequencyPerDay(jpa.getDeploymentFrequencyPerDay())
                .dfLevel(jpa.getDfLevel())
                .leadTimeMedianMinutes(jpa.getLeadTimeMedianMinutes())
                .leadTimeMeanMinutes(jpa.getLeadTimeMeanMinutes())
                .leadTimeP90Minutes(jpa.getLeadTimeP90Minutes())
                .ltLevel(jpa.getLtLevel())
                .totalDeploymentsInPeriod(jpa.getTotalDeploymentsInPeriod())
                .failedDeploymentsInPeriod(jpa.getFailedDeploymentsInPeriod())
                .changeFailureRatePercent(jpa.getChangeFailureRatePercent())
                .cfrLevel(jpa.getCfrLevel())
                .recoveryTimeMedianMinutes(jpa.getRecoveryTimeMedianMinutes())
                .recoveryTimeMeanMinutes(jpa.getRecoveryTimeMeanMinutes())
                .fdrtLevel(jpa.getFdrtLevel())
                .overallLevel(jpa.getOverallLevel())
                .calculatedAt(jpa.getCalculatedAt())
                .build();
    }

    public List<DoraMetricSnapshot> toSnapshotDomainList(List<DoraMetricSnapshotJpaEntity> jpaList) {
        return jpaList.stream().map(this::toSnapshotDomain).toList();
    }
}
