package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.GlobalAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.AnalysisSettings;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.SchedulerConfig;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import com.bemacro.git.infrastructure.adapter.web.dto.CreateDevelopmentAnalysisRequest;
import com.bemacro.git.infrastructure.adapter.web.dto.UpdateDevelopmentAnalysisRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service for managing DevelopmentAnalysis entities.
 *
 * @author Omer Karabas
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DevelopmentAnalysisService {

    private final DevelopmentAnalysisRepository repository;

    @Transactional
    public DevelopmentAnalysis create(CreateDevelopmentAnalysisRequest request) {
        log.info("Creating development analysis: {}", request.name());

        // Check for duplicate
        if (repository.existsByDatasourceIdAndRepositoryFullName(
                request.datasourceId(), request.repositoryFullName())) {
            throw new IllegalArgumentException(
                    "Analysis already exists for this repository: " + request.repositoryFullName());
        }

        DevelopmentAnalysis analysis = DevelopmentAnalysis.builder()
                .datasourceId(request.datasourceId())
                .name(request.name())
                .description(request.description())
                .platform(SCMPlatform.valueOf(request.platform().toUpperCase()))
                .organization(request.organization())
                .repositoryFullName(request.repositoryFullName())
                .repositoryUrl(request.repositoryUrl())
                .defaultBranch(request.defaultBranch())
                .status(AnalysisStatus.PENDING)
                .settings(request.settings() != null ? request.settings() : AnalysisSettings.empty())
                .schedulerConfig(request.schedulerConfig() != null ? request.schedulerConfig()
                        : SchedulerConfig.defaultEnabled())
                .createdBy(request.createdBy())
                .build();

        DevelopmentAnalysis saved = repository.save(analysis);
        log.info("Created development analysis with ID: {}", saved.getId());

        // Auto-start initial sync
        triggerSync(saved.getId());

        return saved;
    }

    @Transactional
    public DevelopmentAnalysis update(UUID id, UpdateDevelopmentAnalysisRequest request) {
        log.info("Updating development analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);

        if (request.name() != null) {
            analysis.setName(request.name());
        }
        if (request.description() != null) {
            analysis.setDescription(request.description());
        }
        if (request.defaultBranch() != null) {
            analysis.setDefaultBranch(request.defaultBranch());
        }
        if (request.settings() != null) {
            analysis.setSettings(request.settings());
        }
        if (request.schedulerConfig() != null) {
            analysis.setSchedulerConfig(request.schedulerConfig());
        }

        return repository.save(analysis);
    }

    @Transactional(readOnly = true)
    public DevelopmentAnalysis getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<DevelopmentAnalysis> listAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public List<DevelopmentAnalysis> listByStatus(AnalysisStatus status) {
        return repository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<DevelopmentAnalysis> listByDatasource(UUID datasourceId) {
        return repository.findByDatasourceId(datasourceId);
    }

    @Transactional
    public TriggerResult triggerSync(UUID id) {
        log.info("Triggering sync for analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);

        if (analysis.getStatus() == AnalysisStatus.RUNNING) {
            return TriggerResult.alreadyRunning(id);
        }

        analysis.startAnalysis();
        repository.save(analysis);

        // TODO: Actual sync logic will be triggered via event/async
        log.info("Sync triggered for analysis: {}", id);

        return TriggerResult.success(id, 0, 0);
    }

    @Transactional
    public TriggerResult triggerReanalysis(UUID id) {
        log.info("Triggering reanalysis for: {}", id);

        DevelopmentAnalysis analysis = getById(id);

        if (analysis.getStatus() == AnalysisStatus.RUNNING) {
            return TriggerResult.alreadyRunning(id);
        }

        analysis.startAnalysis();
        repository.save(analysis);

        // TODO: Actual reanalysis logic
        log.info("Reanalysis triggered for: {}", id);

        return TriggerResult.success(id, 0, 0);
    }

    @Transactional
    public DevelopmentAnalysis pause(UUID id) {
        log.info("Pausing analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);
        analysis.pauseScheduler();

        return repository.save(analysis);
    }

    @Transactional
    public DevelopmentAnalysis resume(UUID id) {
        log.info("Resuming analysis: {}", id);

        DevelopmentAnalysis analysis = getById(id);
        analysis.resumeScheduler();

        return repository.save(analysis);
    }

    @Transactional
    public void delete(UUID id) {
        log.info("Deleting analysis: {}", id);

        if (!repository.findById(id).isPresent()) {
            throw new IllegalArgumentException("Analysis not found: " + id);
        }

        repository.deleteById(id);
        log.info("Deleted analysis: {}", id);
    }

    public record TriggerResult(UUID analysisId, int commits, int prs, String message) {
        public static TriggerResult success(UUID id, int commits, int prs) {
            return new TriggerResult(id, commits, prs, "Success");
        }

        public static TriggerResult alreadyRunning(UUID id) {
            return new TriggerResult(id, 0, 0, "Already running");
        }

        public static TriggerResult failure(UUID id, String message) {
            return new TriggerResult(id, 0, 0, message);
        }
    }
}
