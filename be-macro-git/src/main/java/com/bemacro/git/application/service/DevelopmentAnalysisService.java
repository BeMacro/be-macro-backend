package com.bemacro.git.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.git.application.port.input.command.CreateAnalysisCommand;
import com.bemacro.git.application.port.input.command.UpdateAnalysisCommand;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.service.creation.AnalysisCreationService;
import com.bemacro.git.application.service.lifecycle.AnalysisLifecycleService;
import com.bemacro.git.application.service.sync.AnalysisSyncTriggerService;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.exception.GitErrorCode;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.infrastructure.adapter.web.dto.DiscoveryResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DevelopmentAnalysisService {

    private final DevelopmentAnalysisRepository repository;
    private final AnalysisCreationService creationService;
    private final AnalysisSyncTriggerService syncTriggerService;
    private final AnalysisLifecycleService lifecycleService;

    @Transactional
    public DevelopmentAnalysis createAnalysis(CreateAnalysisCommand command) {
        return creationService.createAnalysis(command);
    }

    @Transactional
    public DiscoveryResult discoverAndCreateAnalyses(UUID datasourceId, String organization, String createdBy) {
        return creationService.discoverAndCreateAnalyses(datasourceId, organization, createdBy);
    }

    @Transactional
    public DevelopmentAnalysis update(UUID id, UpdateAnalysisCommand command) {
        return lifecycleService.update(id, command);
    }

    @Transactional(readOnly = true)
    public DevelopmentAnalysis getById(UUID id) {
        return Assert.requirePresent(repository.findById(id),
                GitErrorCode.ANALYSIS_NOT_FOUND, "git.error.analysisNotFound");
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
    public List<DevelopmentAnalysis> listByStatus(String status) {
        return listByStatus(AnalysisStatus.valueOf(status.toUpperCase()));
    }

    @Transactional(readOnly = true)
    public List<DevelopmentAnalysis> listByDatasource(UUID datasourceId) {
        return repository.findByDatasourceId(datasourceId);
    }

    @Transactional
    public AnalysisSyncTriggerService.TriggerResult triggerSync(UUID id) {
        return syncTriggerService.triggerSync(id);
    }

    @Transactional
    public AnalysisSyncTriggerService.TriggerResult triggerReanalysis(UUID id) {
        return syncTriggerService.triggerReanalysis(id);
    }

    @Transactional
    public DevelopmentAnalysis pause(UUID id) {
        return lifecycleService.pause(id);
    }

    @Transactional
    public DevelopmentAnalysis resume(UUID id) {
        return lifecycleService.resume(id);
    }

    @Transactional
    public DevelopmentAnalysis reset(UUID id) {
        DevelopmentAnalysis analysis = lifecycleService.reset(id);
        syncTriggerService.triggerSync(id);
        return analysis;
    }

    @Transactional
    public void delete(UUID id) {
        lifecycleService.delete(id);
    }
}
