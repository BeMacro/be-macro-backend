package com.bemacro.git.presentation.controller;

import com.bemacro.git.application.port.input.command.CreateAnalysisCommand;
import com.bemacro.git.application.port.input.command.UpdateAnalysisCommand;
import com.bemacro.git.application.service.CommitMetricsPersistenceService;
import com.bemacro.git.application.service.DevelopmentAnalysisService;
import com.bemacro.git.application.service.AnalysisSyncTriggerService.TriggerResult;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.ExcludedCommitService;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.ExcludedCommit;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.presentation.request.CreateDevelopmentAnalysisRequest;
import com.bemacro.git.presentation.dto.DevelopmentAnalysisDto;
import com.bemacro.git.application.dto.DiscoveryResult;
import com.bemacro.git.presentation.request.ExcludeCommitRequest;
import com.bemacro.git.presentation.dto.ExcludedCommitDto;
import com.bemacro.git.presentation.request.UpdateDevelopmentAnalysisRequest;
import com.bemacro.git.presentation.mapper.AnalysisCommandMapper;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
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
    @RequirePermission("git.view")
    public ApiResponse<List<DevelopmentAnalysisDto>> listAll() {
        log.debug("Listing all development analyses");

        List<DevelopmentAnalysisDto> analyses = developmentAnalysisService.listAll()
                .stream()
                .map(DevelopmentAnalysisDto::from)
                .toList();

        return ApiResponse.success(analyses);
    }

    /**
     * Gets a development analysis by ID.
     */
    @GetMapping("/{id}")
    @RequirePermission("git.view")
    public ApiResponse<DevelopmentAnalysisDto> getById(@PathVariable UUID id) {
        log.debug("Getting development analysis: {}", id);

        DevelopmentAnalysis analysis = developmentAnalysisService.getById(id);
        return ApiResponse.success(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Creates a single development analysis for a repository.
     */
    @PostMapping
    @RequirePermission("development.manage")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DevelopmentAnalysisDto> create(@Valid @RequestBody CreateDevelopmentAnalysisRequest request) {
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
    @RequirePermission("development.manage")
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
    @RequirePermission("development.manage")
    public ApiResponse<DevelopmentAnalysisDto> update(@PathVariable UUID id,
            @Valid @RequestBody UpdateDevelopmentAnalysisRequest request) {
        log.info("Updating development analysis: {}", id);

        UpdateAnalysisCommand command = analysisCommandMapper.toCommand(request);
        DevelopmentAnalysis analysis = developmentAnalysisService.update(id, command);
        return ApiResponse.success(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Bu analizin kayıtlı ayarları (analiz tablosundan; hesaplamalarda kullanılan formatta).
     */
    @GetMapping("/{id}/effective-settings")
    @RequirePermission("git.view")
    public ApiResponse<DevelopmentAnalysisSettingsSnapshot> getEffectiveSettings(@PathVariable UUID id) {
        log.debug("Getting settings for analysis: {}", id);
        DevelopmentAnalysisSettingsSnapshot settings = developmentAnalysisSettingsService.getSettings(id);
        return ApiResponse.success(settings);
    }

    /**
     * Lists analyses by status.
     */
    @GetMapping("/status/{status}")
    @RequirePermission("git.view")
    public ApiResponse<List<DevelopmentAnalysisDto>> listByStatus(@PathVariable String status) {
        log.debug("Listing analyses by status: {}", status);
        List<DevelopmentAnalysisDto> analyses = developmentAnalysisService.listByStatus(status)
                .stream()
                .map(DevelopmentAnalysisDto::from)
                .toList();
        return ApiResponse.success(analyses);
    }

    /**
     * Lists analyses for a datasource.
     */
    @GetMapping("/datasource/{datasourceId}")
    @RequirePermission("git.view")
    public ApiResponse<List<DevelopmentAnalysisDto>> listByDatasource(@PathVariable UUID datasourceId) {
        log.debug("Listing analyses for datasource: {}", datasourceId);

        List<DevelopmentAnalysisDto> analyses = developmentAnalysisService.listByDatasource(datasourceId)
                .stream()
                .map(DevelopmentAnalysisDto::from)
                .toList();

        return ApiResponse.success(analyses);
    }

    /**
     * Triggers manual sync for an analysis.
     */
    @PostMapping("/{id}/sync")
    @RequirePermission("development.manage")
    public ApiResponse<TriggerResult> triggerSync(@PathVariable UUID id) {
        log.info("Triggering sync for analysis: {}", id);

        TriggerResult result = developmentAnalysisService.triggerSync(id);
        return ApiResponse.success(result);
    }

    /**
     * Triggers manual reanalysis (recalculates metrics and runs bottleneck detection).
     */
    @PostMapping("/{id}/reanalyze")
    @RequirePermission("development.manage")
    public ApiResponse<TriggerResult> triggerReanalysis(@PathVariable UUID id) {
        log.info("Triggering reanalysis for: {}", id);

        TriggerResult result = developmentAnalysisService.triggerReanalysis(id);
        return ApiResponse.success(result);
    }

    /**
     * Recalculates commit metrics (contribution score, work type breakdown) for an analysis.
     * Use this to update metrics after settings changes or to fix missing metrics.
     */
    @PostMapping("/{id}/recalculate-metrics")
    @RequirePermission("development.manage")
    public ApiResponse<MetricsRecalculationResult> recalculateMetrics(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean force) {
        log.info("Recalculating metrics for analysis: {}, force: {}", id, force);

        int processed;
        if (force) {
            processed = commitMetricsPersistenceService.forceRecalculateAllMetrics(id);
        } else {
            processed = commitMetricsPersistenceService.calculateAndPersistMetrics(id);
        }

        return ApiResponse.success(new MetricsRecalculationResult(id, processed, force));
    }

    public record MetricsRecalculationResult(UUID analysisId, int commitsProcessed, boolean forced) {}

    /**
     * Hard-resets an analysis: clears all accumulated data but preserves configuration.
     * Status is set to PENDING. User must manually trigger sync afterwards.
     */
    @PostMapping("/{id}/reset")
    @RequirePermission("development.manage")
    public ApiResponse<DevelopmentAnalysisDto> reset(@PathVariable UUID id) {
        log.info("Hard-resetting analysis: {}", id);

        DevelopmentAnalysis analysis = developmentAnalysisService.reset(id);
        return ApiResponse.success(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Pauses scheduler for an analysis.
     */
    @PostMapping("/{id}/pause")
    @RequirePermission("development.manage")
    public ApiResponse<DevelopmentAnalysisDto> pause(@PathVariable UUID id) {
        log.info("Pausing analysis: {}", id);

        DevelopmentAnalysis analysis = developmentAnalysisService.pause(id);
        return ApiResponse.success(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Resumes scheduler for an analysis.
     */
    @PostMapping("/{id}/resume")
    @RequirePermission("development.manage")
    public ApiResponse<DevelopmentAnalysisDto> resume(@PathVariable UUID id) {
        log.info("Resuming analysis: {}", id);

        DevelopmentAnalysis analysis = developmentAnalysisService.resume(id);
        return ApiResponse.success(DevelopmentAnalysisDto.from(analysis));
    }

    /**
     * Deletes an analysis.
     */
    @DeleteMapping("/{id}")
    @RequirePermission("development.manage")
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
    @RequirePermission("git.view")
    public ApiResponse<List<ExcludedCommitDto>> getExcludedCommits(@PathVariable UUID id) {
        log.debug("Getting excluded commits for analysis: {}", id);

        List<ExcludedCommitDto> excludedCommits = excludedCommitService.getExcludedCommits(id)
                .stream()
                .map(ExcludedCommitDto::from)
                .toList();

        return ApiResponse.success(excludedCommits);
    }

    /**
     * Excludes a commit from an analysis.
     */
    @PostMapping("/{id}/excluded-commits")
    @RequirePermission("development.manage")
    public ApiResponse<ExcludedCommitDto> excludeCommit(
            @PathVariable UUID id,
            @Valid @RequestBody ExcludeCommitRequest request) {
        log.info("Excluding commit {} from analysis {}", request.commitSha(), id);

        ExcludedCommit excluded = excludedCommitService.excludeCommit(
                id,
                request.commitSha(),
                getCurrentUsername(),
                request.reason()
        );

        return ApiResponse.success(ExcludedCommitDto.from(excluded));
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
    @RequirePermission("development.manage")
    public ResponseEntity<Void> includeCommit(
            @PathVariable UUID id,
            @PathVariable String commitSha) {
        log.info("Re-including commit {} in analysis {}", commitSha, id);

        excludedCommitService.includeCommit(id, commitSha);
        return ResponseEntity.noContent().build();
    }
}
