package com.bemacro.dora.infrastructure.adapter.persistence.mapper;

import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DeploymentJpaEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DeploymentDataAccessMapper {

    public DeploymentJpaEntity toJpaEntity(Deployment domain) {
        return DeploymentJpaEntity.builder()
                .id(domain.getId())
                .doraAnalysisId(domain.getDoraAnalysisId())
                .externalId(domain.getExternalId())
                .environment(domain.getEnvironment())
                .status(domain.getStatus())
                .startedAt(domain.getStartedAt())
                .completedAt(domain.getCompletedAt())
                .commitSha(domain.getCommitSha())
                .pipelineName(domain.getPipelineName())
                .pipelineRunId(domain.getPipelineRunId())
                .triggeredBy(domain.getTriggeredBy())
                .rawJson(domain.getRawJson())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }

    public Deployment toDomain(DeploymentJpaEntity jpa) {
        return Deployment.builder()
                .id(jpa.getId())
                .doraAnalysisId(jpa.getDoraAnalysisId())
                .externalId(jpa.getExternalId())
                .environment(jpa.getEnvironment())
                .status(jpa.getStatus())
                .startedAt(jpa.getStartedAt())
                .completedAt(jpa.getCompletedAt())
                .commitSha(jpa.getCommitSha())
                .pipelineName(jpa.getPipelineName())
                .pipelineRunId(jpa.getPipelineRunId())
                .triggeredBy(jpa.getTriggeredBy())
                .rawJson(jpa.getRawJson())
                .createdAt(jpa.getCreatedAt())
                .updatedAt(jpa.getUpdatedAt())
                .build();
    }

    public List<Deployment> toDomainList(List<DeploymentJpaEntity> jpaList) {
        return jpaList.stream().map(this::toDomain).toList();
    }
}
