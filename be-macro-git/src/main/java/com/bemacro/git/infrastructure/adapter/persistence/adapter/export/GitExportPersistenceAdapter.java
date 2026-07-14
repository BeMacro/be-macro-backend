package com.bemacro.git.infrastructure.adapter.persistence.adapter.export;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.SortDirection;
import com.bemacro.git.infrastructure.adapter.persistence.entity.export.GitExportFileContent;
import com.bemacro.git.infrastructure.adapter.persistence.entity.export.GitExportHistory;
import com.bemacro.git.infrastructure.adapter.persistence.entity.export.GitExportJob;
import com.bemacro.git.infrastructure.adapter.persistence.repository.export.GitExportFileContentJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.export.GitExportHistoryJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.export.GitExportJobJpaRepository;
import com.bemacro.widgetexport.application.port.input.ExportPersistencePort;
import com.bemacro.widgetexport.domain.exception.ExportErrorCode;
import com.bemacro.widgetexport.domain.exception.ExportException;
import com.bemacro.widgetexport.domain.model.ExportHistoryInfo;
import com.bemacro.widgetexport.domain.model.ExportJobInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitExportPersistenceAdapter implements ExportPersistencePort {

    private static final String NAMESPACE = "GIT";

    private final GitExportJobJpaRepository jobRepository;
    private final GitExportFileContentJpaRepository fileContentRepository;
    private final GitExportHistoryJpaRepository historyRepository;

    @Override
    public String getNamespace() {
        return NAMESPACE;
    }

    // === Job CRUD ===

    @Override
    @Transactional
    public ExportJobInfo createJob(ExportJobInfo job) {
        GitExportJob entity = toEntity(job);
        GitExportJob saved = jobRepository.save(entity);
        return toInfo(saved);
    }

    @Override
    @Transactional
    public ExportJobInfo updateJob(ExportJobInfo job) {
        GitExportJob existing = jobRepository.findById(job.id())
                .orElseThrow(() -> new ExportException(ExportErrorCode.EXPORT_NOT_FOUND,
                        "Git export job not found: " + job.id()));

        // Only update non-null fields
        if (job.status() != null) existing.setStatus(job.status());
        if (job.fileName() != null) existing.setFileName(job.fileName());
        if (job.fileSize() != null) existing.setFileSize(job.fileSize());
        if (job.rowCount() != null) existing.setRowCount(job.rowCount());
        if (job.startedAt() != null) existing.setStartedAt(job.startedAt());
        if (job.completedAt() != null) existing.setCompletedAt(job.completedAt());
        if (job.durationMs() != null) existing.setDurationMs(job.durationMs());
        if (job.errorMessage() != null) existing.setErrorMessage(job.errorMessage());

        GitExportJob saved = jobRepository.save(existing);
        return toInfo(saved);
    }

    @Override
    public Optional<ExportJobInfo> findJob(UUID id) {
        return jobRepository.findById(id).map(this::toInfo);
    }

    // === File Content ===

    @Override
    @Transactional
    public void storeFileContent(UUID jobId, byte[] content) {
        GitExportFileContent entity = GitExportFileContent.builder()
                .exportJobId(jobId)
                .fileData(content)
                .build();
        fileContentRepository.save(entity);
    }

    @Override
    public byte[] loadFileContent(UUID jobId) {
        return fileContentRepository.findByExportJobId(jobId)
                .map(GitExportFileContent::getFileData)
                .orElseThrow(() -> new ExportException(ExportErrorCode.EXPORT_NOT_FOUND,
                        "File content not found for job: " + jobId));
    }

    // === Retention ===

    @Override
    public long countUnpinnedByUser(String createdBy) {
        return jobRepository.countByCreatedByAndPinnedFalse(createdBy);
    }

    @Override
    public List<UUID> findOldestUnpinnedByUser(String createdBy, int limit) {
        return jobRepository.findOldestUnpinnedByUser(createdBy, PageRequest.of(0, limit));
    }

    @Override
    @Transactional
    public void deleteJob(UUID jobId) {
        fileContentRepository.deleteByExportJobId(jobId);
        jobRepository.deleteById(jobId);
    }

    // === Cleanup ===

    @Override
    public List<UUID> findCleanupCandidates(Instant failedThreshold) {
        return jobRepository.findCleanupCandidates(failedThreshold);
    }

    // === History ===

    @Override
    @Transactional
    public void recordHistory(ExportHistoryInfo info) {
        GitExportHistory entity = GitExportHistory.builder()
                .exportJobId(info.exportJobId())
                .analysisId(info.analysisId())
                .widgetType(info.widgetType())
                .format(info.format())
                .status(info.status())
                .rowCount(info.rowCount())
                .fileSize(info.fileSize())
                .durationMs(info.durationMs())
                .occurredAt(info.occurredAt())
                .createdBy(info.createdBy())
                .errorMessage(info.errorMessage())
                .build();
        historyRepository.save(entity);
    }

    @Override
    public PortPage<ExportHistoryInfo> getHistory(String createdBy, PortPageable portPageable) {
        Pageable springPageable = toSpringPageable(portPageable);
        return PortPage.from(historyRepository.findByCreatedBy(createdBy, springPageable)
                .map(this::toHistoryInfo));
    }

    private static Pageable toSpringPageable(PortPageable portPageable) {
        if (portPageable == null || !portPageable.isSorted()) {
            return PageRequest.of(portPageable.getPage(), portPageable.getSize());
        }
        Sort.Direction direction = portPageable.getSortDirection() == SortDirection.DESC
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(portPageable.getPage(), portPageable.getSize(),
                Sort.by(direction, portPageable.getSortField()));
    }

    // === Pin ===

    @Override
    @Transactional
    public void togglePin(UUID jobId, boolean pinned) {
        GitExportJob job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ExportException(ExportErrorCode.EXPORT_NOT_FOUND,
                        "Git export job not found: " + jobId));
        job.setPinned(pinned);
        jobRepository.save(job);
    }

    // === Mapping Helpers ===

    private GitExportJob toEntity(ExportJobInfo info) {
        return GitExportJob.builder()
                .id(info.id())
                .analysisId(info.analysisId())
                .widgetType(info.widgetType())
                .format(info.format())
                .status(info.status())
                .fileName(info.fileName())
                .fileSize(info.fileSize())
                .contentType(info.contentType())
                .rowCount(info.rowCount())
                .createdBy(info.createdBy())
                .pinned(info.pinned())
                .startedAt(info.startedAt())
                .completedAt(info.completedAt())
                .durationMs(info.durationMs())
                .errorMessage(info.errorMessage())
                .filtersJson(info.filtersJson())
                .build();
    }

    private ExportJobInfo toInfo(GitExportJob entity) {
        return ExportJobInfo.builder()
                .id(entity.getId())
                .analysisId(entity.getAnalysisId())
                .widgetType(entity.getWidgetType())
                .format(entity.getFormat())
                .status(entity.getStatus())
                .fileName(entity.getFileName())
                .fileSize(entity.getFileSize())
                .contentType(entity.getContentType())
                .rowCount(entity.getRowCount())
                .createdBy(entity.getCreatedBy())
                .pinned(entity.isPinned())
                .startedAt(entity.getStartedAt())
                .completedAt(entity.getCompletedAt())
                .durationMs(entity.getDurationMs())
                .errorMessage(entity.getErrorMessage())
                .filtersJson(entity.getFiltersJson())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private ExportHistoryInfo toHistoryInfo(GitExportHistory entity) {
        return ExportHistoryInfo.builder()
                .id(entity.getId())
                .exportJobId(entity.getExportJobId())
                .analysisId(entity.getAnalysisId())
                .widgetType(entity.getWidgetType())
                .format(entity.getFormat())
                .status(entity.getStatus())
                .rowCount(entity.getRowCount())
                .fileSize(entity.getFileSize())
                .durationMs(entity.getDurationMs())
                .occurredAt(entity.getOccurredAt())
                .createdBy(entity.getCreatedBy())
                .errorMessage(entity.getErrorMessage())
                .build();
    }
}
