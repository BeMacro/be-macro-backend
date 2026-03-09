package com.bemacro.dora.infrastructure.adapter.web;

import com.bemacro.dora.application.service.DoraAnalysisService;
import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.model.dto.DeploymentDto;
import com.bemacro.dora.model.dto.DoraMetricsSummaryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dora/analyses/{analysisId}")
@RequiredArgsConstructor
public class DoraDataController {

    private final DoraAnalysisService analysisService;
    private final DeploymentRepository deploymentRepository;
    private final DoraMetricSnapshotRepository snapshotRepository;

    @GetMapping("/environments")
    public ResponseEntity<List<DoraEnvironmentConfig>> getEnvironments(@PathVariable UUID analysisId) {
        return ResponseEntity.ok(analysisService.getEnvironmentConfigs(analysisId));
    }

    @PutMapping("/environments")
    public ResponseEntity<Void> updateEnvironments(@PathVariable UUID analysisId, @RequestBody List<DoraEnvironmentConfig> configs) {
        analysisService.updateEnvironmentConfigs(analysisId, configs);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/deployments")
    public ResponseEntity<List<DeploymentDto>> getDeployments(@PathVariable UUID analysisId) {
        List<DeploymentDto> deployments = deploymentRepository.findByAnalysisId(analysisId).stream()
                .map(this::toDeploymentDto)
                .toList();
        return ResponseEntity.ok(deployments);
    }

    @GetMapping("/metrics")
    public ResponseEntity<DoraMetricsSummaryDto> getLatestMetrics(@PathVariable UUID analysisId) {
        return snapshotRepository.findLatestByAnalysisId(analysisId)
                .map(this::toSummaryDto)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/metrics/history")
    public ResponseEntity<List<DoraMetricsSummaryDto>> getMetricsHistory(
            @PathVariable UUID analysisId,
            @RequestParam(required = false) Instant startDate,
            @RequestParam(required = false) Instant endDate) {
        Instant start = startDate != null ? startDate : Instant.now().minusSeconds(90L * 24 * 3600);
        Instant end = endDate != null ? endDate : Instant.now();

        List<DoraMetricsSummaryDto> history = snapshotRepository.findByAnalysisIdAndPeriodBetween(analysisId, start, end)
                .stream()
                .map(this::toSummaryDto)
                .toList();
        return ResponseEntity.ok(history);
    }

    private DeploymentDto toDeploymentDto(Deployment deployment) {
        return DeploymentDto.builder()
                .id(deployment.getId())
                .externalId(deployment.getExternalId())
                .environment(deployment.getEnvironment())
                .status(deployment.getStatus())
                .startedAt(deployment.getStartedAt())
                .completedAt(deployment.getCompletedAt())
                .commitSha(deployment.getCommitSha())
                .pipelineName(deployment.getPipelineName())
                .pipelineRunId(deployment.getPipelineRunId())
                .triggeredBy(deployment.getTriggeredBy())
                .build();
    }

    private DoraMetricsSummaryDto toSummaryDto(DoraMetricSnapshot snapshot) {
        return DoraMetricsSummaryDto.builder()
                .deploymentFrequencyPerDay(snapshot.getDeploymentFrequencyPerDay())
                .dfLevel(snapshot.getDfLevel())
                .leadTimeMedianMinutes(snapshot.getLeadTimeMedianMinutes())
                .ltLevel(snapshot.getLtLevel())
                .changeFailureRatePercent(snapshot.getChangeFailureRatePercent())
                .cfrLevel(snapshot.getCfrLevel())
                .recoveryTimeMedianMinutes(snapshot.getRecoveryTimeMedianMinutes())
                .fdrtLevel(snapshot.getFdrtLevel())
                .overallLevel(snapshot.getOverallLevel())
                .build();
    }
}
