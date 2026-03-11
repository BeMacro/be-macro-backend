package com.bemacro.git.infrastructure.adapter.web;

import com.bemacro.git.application.port.input.command.CreateAnalysisCommand;
import com.bemacro.git.application.port.input.command.UpdateAnalysisCommand;
import com.bemacro.git.application.service.CommitMetricsPersistenceService;
import com.bemacro.git.application.service.DevelopmentAnalysisService;
import com.bemacro.git.application.service.sync.AnalysisSyncTriggerService;
import com.bemacro.git.application.service.sync.AnalysisSyncTriggerService.TriggerResult;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.ExcludedCommitService;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.ExcludedCommit;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.infrastructure.adapter.web.dto.CreateDevelopmentAnalysisRequest;
import com.bemacro.git.infrastructure.adapter.web.dto.DevelopmentAnalysisDto;
import com.bemacro.git.infrastructure.adapter.web.dto.DiscoveryResult;
import com.bemacro.git.infrastructure.adapter.web.dto.ExcludeCommitRequest;
import com.bemacro.git.infrastructure.adapter.web.dto.ExcludedCommitDto;
import com.bemacro.git.infrastructure.adapter.web.dto.UpdateDevelopmentAnalysisRequest;
import com.bemacro.git.infrastructure.adapter.web.mapper.AnalysisCommandMapper;
import com.bemacro.common.model.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for DevelopmentAnalysis management.
 *
 * @author Omer Karabas
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/development-analyses")
@RequiredArgsConstructor
public class DevelopmentAnalysisController {

    private final DevelopmentAnalysisService developmentAnalysisService;
    private final DevelopmentAnalysisSettingsService developmentAnalysisSettingsService;
    private final ExcludedCommitService excludedCommitService;
    private final CommitMetricsPersistenceService commitMetricsPersistenceService;
    private final AnalysisCommandMapper analysisCommandMapper;

    /**
     * Lists all development analyses.
     */
    @GetMapping
    public ResponseEntity<List<DevelopmentAnalysisDto>> listAll() {
        log.debug("Listing all development analyses");

        List<DevelopmentAnalysisDto> analyses = developmentAnalysisService.listAll()
                .stream()
                .map(DevelopmentAnalysisDto::from)
                .toList();

        return ResponseEntity.ok(analyses);
    }

    /**
     * Gets a development analysis by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<DevelopmentAnalysisDto> getById(@PathVariable UUID id) {
        log.debug("Getting development analysis: {}", id);

        DevelopmentAnalysis analysis = developmentAnalysisService.getById(id);
        return ResponseEntity.ok(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Creates a single development analysis for a repository.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DevelopmentAnalysisDto> create(@RequestBody CreateDevelopmentAnalysisRequest request) {
        log.info("Creating development analysis: {} for repo: {}", request.name(), request.repositoryFullName());

        CreateAnalysisCommand command = analysisCommandMapper.toCommand(request);
        DevelopmentAnalysis analysis = developmentAnalysisService.createAnalysis(command);
        return ApiResponse.success(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Discovers all repositories for a datasource and creates analyses for each.
     * Skips repositories that already have an analysis.
     */
    @PostMapping("/discovery/{datasourceId}")
    public ApiResponse<DiscoveryResult> discoverRepositories(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String organization) {
        log.info("Discovering repositories for datasource: {}, organization: {}", datasourceId, organization);

        DiscoveryResult result = developmentAnalysisService.discoverAndCreateAnalyses(
                datasourceId, organization, getCurrentUsername());
        return ApiResponse.success(result);
    }

    /**
     * Updates an existing development analysis.
     */
    @PutMapping("/{id}")
    public ResponseEntity<DevelopmentAnalysisDto> update(@PathVariable UUID id,
            @RequestBody UpdateDevelopmentAnalysisRequest request) {
        log.info("Updating development analysis: {}", id);

        UpdateAnalysisCommand command = analysisCommandMapper.toCommand(request);
        DevelopmentAnalysis analysis = developmentAnalysisService.update(id, command);
        return ResponseEntity.ok(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Bu analizin kayıtlı ayarları (analiz tablosundan; hesaplamalarda kullanılan formatta).
     */
    @GetMapping("/{id}/effective-settings")
    public ResponseEntity<DevelopmentAnalysisSettingsSnapshot> getEffectiveSettings(@PathVariable UUID id) {
        log.debug("Getting settings for analysis: {}", id);
        DevelopmentAnalysisSettingsSnapshot settings = developmentAnalysisSettingsService.getSettings(id);
        return ResponseEntity.ok(settings);
    }

    /**
     * Lists analyses by status.
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<DevelopmentAnalysisDto>> listByStatus(@PathVariable String status) {
        log.debug("Listing analyses by status: {}", status);
        List<DevelopmentAnalysisDto> analyses = developmentAnalysisService.listByStatus(status)
                .stream()
                .map(DevelopmentAnalysisDto::from)
                .toList();
        return ResponseEntity.ok(analyses);
    }

    /**
     * Lists analyses for a datasource.
     */
    @GetMapping("/datasource/{datasourceId}")
    public ResponseEntity<List<DevelopmentAnalysisDto>> listByDatasource(@PathVariable UUID datasourceId) {
        log.debug("Listing analyses for datasource: {}", datasourceId);

        List<DevelopmentAnalysisDto> analyses = developmentAnalysisService.listByDatasource(datasourceId)
                .stream()
                .map(DevelopmentAnalysisDto::from)
                .toList();

        return ResponseEntity.ok(analyses);
    }

    /**
     * Triggers manual sync for an analysis.
     */
    @PostMapping("/{id}/sync")
    public ResponseEntity<TriggerResult> triggerSync(@PathVariable UUID id) {
        log.info("Triggering sync for analysis: {}", id);

        TriggerResult result = developmentAnalysisService.triggerSync(id);
        return ResponseEntity.ok(result);
    }

    /**
     * Triggers manual reanalysis (recalculates metrics and runs bottleneck detection).
     */
    @PostMapping("/{id}/reanalyze")
    public ResponseEntity<TriggerResult> triggerReanalysis(@PathVariable UUID id) {
        log.info("Triggering reanalysis for: {}", id);

        TriggerResult result = developmentAnalysisService.triggerReanalysis(id);
        return ResponseEntity.ok(result);
    }

    /**
     * Recalculates commit metrics (contribution score, work type breakdown) for an analysis.
     * Use this to update metrics after settings changes or to fix missing metrics.
     */
    @PostMapping("/{id}/recalculate-metrics")
    public ResponseEntity<MetricsRecalculationResult> recalculateMetrics(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean force) {
        log.info("Recalculating metrics for analysis: {}, force: {}", id, force);

        int processed;
        if (force) {
            processed = commitMetricsPersistenceService.forceRecalculateAllMetrics(id);
        } else {
            processed = commitMetricsPersistenceService.calculateAndPersistMetrics(id);
        }

        return ResponseEntity.ok(new MetricsRecalculationResult(id, processed, force));
    }

    public record MetricsRecalculationResult(UUID analysisId, int commitsProcessed, boolean forced) {}

    /**
     * Hard-resets an analysis: clears all accumulated data but preserves configuration.
     * Status is set to PENDING. User must manually trigger sync afterwards.
     */
    @PostMapping("/{id}/reset")
    public ResponseEntity<DevelopmentAnalysisDto> reset(@PathVariable UUID id) {
        log.info("Hard-resetting analysis: {}", id);

        DevelopmentAnalysis analysis = developmentAnalysisService.reset(id);
        return ResponseEntity.ok(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Pauses scheduler for an analysis.
     */
    @PostMapping("/{id}/pause")
    public ResponseEntity<DevelopmentAnalysisDto> pause(@PathVariable UUID id) {
        log.info("Pausing analysis: {}", id);

        DevelopmentAnalysis analysis = developmentAnalysisService.pause(id);
        return ResponseEntity.ok(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Resumes scheduler for an analysis.
     */
    @PostMapping("/{id}/resume")
    public ResponseEntity<DevelopmentAnalysisDto> resume(@PathVariable UUID id) {
        log.info("Resuming analysis: {}", id);

        DevelopmentAnalysis analysis = developmentAnalysisService.resume(id);
        return ResponseEntity.ok(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Deletes an analysis.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        log.info("Deleting analysis: {}", id);

        developmentAnalysisService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ============ Excluded Commits Endpoints ============

    /**
     * Gets all excluded commits for an analysis.
     */
    @GetMapping("/{id}/excluded-commits")
    public ResponseEntity<List<ExcludedCommitDto>> getExcludedCommits(@PathVariable UUID id) {
        log.debug("Getting excluded commits for analysis: {}", id);

        List<ExcludedCommitDto> excludedCommits = excludedCommitService.getExcludedCommits(id)
                .stream()
                .map(ExcludedCommitDto::from)
                .toList();

        return ResponseEntity.ok(excludedCommits);
    }

    /**
     * Excludes a commit from an analysis.
     */
    @PostMapping("/{id}/excluded-commits")
    public ResponseEntity<ExcludedCommitDto> excludeCommit(
            @PathVariable UUID id,
            @RequestBody ExcludeCommitRequest request) {
        log.info("Excluding commit {} from analysis {}", request.commitSha(), id);

        ExcludedCommit excluded = excludedCommitService.excludeCommit(
                id,
                request.commitSha(),
                getCurrentUsername(),
                request.reason()
        );

        return ResponseEntity.ok(ExcludedCommitDto.from(excluded));
    }

    /**
     * Gets the current authenticated username from security context.
     * Returns null if no authentication is available (backwards compatible).
     */
    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return (auth != null && auth.isAuthenticated()) ? auth.getName() : null;
    }

    /**
     * Re-includes a previously excluded commit.
     */
    @DeleteMapping("/{id}/excluded-commits/{commitSha}")
    public ResponseEntity<Void> includeCommit(
            @PathVariable UUID id,
            @PathVariable String commitSha) {
        log.info("Re-including commit {} in analysis {}", commitSha, id);

        excludedCommitService.includeCommit(id, commitSha);
        return ResponseEntity.noContent().build();
    }
}
