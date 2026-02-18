package com.bemacro.widgetexport.application.port.input;

import com.bemacro.widgetexport.domain.model.ExportHistoryInfo;
import com.bemacro.widgetexport.domain.model.ExportJobInfo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExportPersistencePort {

    /** Namespace identifier: "GIT", "SPECIFICATION", etc. */
    String getNamespace();

    // === Job CRUD ===
    ExportJobInfo createJob(ExportJobInfo job);

    ExportJobInfo updateJob(ExportJobInfo job);

    Optional<ExportJobInfo> findJob(UUID id);

    // === File Content ===
    void storeFileContent(UUID jobId, byte[] content);

    byte[] loadFileContent(UUID jobId);

    // === Retention ===
    long countUnpinnedByUser(String createdBy);

    List<UUID> findOldestUnpinnedByUser(String createdBy, int limit);

    void deleteJob(UUID jobId);

    // === Cleanup ===
    List<UUID> findCleanupCandidates(Instant failedThreshold);

    // === History ===
    void recordHistory(ExportHistoryInfo info);

    Page<ExportHistoryInfo> getHistory(String createdBy, Pageable pageable);

    // === Pin ===
    void togglePin(UUID jobId, boolean pinned);
}
