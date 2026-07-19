package com.bemacro.widgetexport.application.service;

import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.WidgetRegistry;
import com.bemacro.widgetexport.application.model.*;
import com.bemacro.widgetexport.application.port.input.ExportPersistencePort;
import com.bemacro.widgetexport.application.port.output.*;
import com.bemacro.widgetexport.domain.enums.ExportStatus;
import com.bemacro.widgetexport.domain.exception.ExportErrorCode;
import com.bemacro.widgetexport.domain.exception.ExportException;
import com.bemacro.widgetexport.domain.model.ExportHistoryInfo;
import com.bemacro.widgetexport.domain.model.ExportJobInfo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.apache.commons.collections4.CollectionUtils;
import java.util.stream.Collectors;

@Slf4j
@Service
public class WidgetExportService {

    private final ExportPersistenceLookupPort persistenceRegistry;
    private final FormatExporterLookupPort exporterRegistry;
    private final WidgetDataTableAdapterLookupPort adapterRegistry;
    private final WidgetDataFetcher dataFetcher;
    private final WidgetRegistry widgetRegistry;
    private final ExportRetentionService retentionService;
    private final ObjectMapper objectMapper;
    private final ExportConfigurationPort properties;
    private final WidgetExportService self;

    public WidgetExportService(
            ExportPersistenceLookupPort persistenceRegistry,
            FormatExporterLookupPort exporterRegistry,
            WidgetDataTableAdapterLookupPort adapterRegistry,
            WidgetDataFetcher dataFetcher,
            WidgetRegistry widgetRegistry,
            ExportRetentionService retentionService,
            ObjectMapper objectMapper,
            ExportConfigurationPort properties,
            @Lazy WidgetExportService self) {
        this.persistenceRegistry = persistenceRegistry;
        this.exporterRegistry = exporterRegistry;
        this.adapterRegistry = adapterRegistry;
        this.dataFetcher = dataFetcher;
        this.widgetRegistry = widgetRegistry;
        this.retentionService = retentionService;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.self = self;
    }

    public ExportResponse initiateExport(ExportRequest request, String createdBy) {
        ExportPersistencePort port = persistenceRegistry.getPort(request.getWidgetType());

        String filtersJson = serializeFilters(request);
        String fileName = generateFileName(request);

        ExportJobInfo job = port.createJob(ExportJobInfo.builder()
                .analysisId(request.getAnalysisId())
                .widgetType(request.getWidgetType())
                .format(request.getFormat())
                .status(ExportStatus.PENDING)
                .fileName(fileName)
                .contentType(request.getFormat().getContentType())
                .createdBy(createdBy)
                .pinned(false)
                .filtersJson(filtersJson)
                .build());

        long estimatedRows = dataFetcher.estimateRowCount(request);

        if (estimatedRows > properties.getAsyncThreshold()) {
            self.executeExportAsync(job.id(), request, createdBy);
            return ExportResponse.builder()
                    .jobId(job.id())
                    .status(ExportStatus.PROCESSING)
                    .message("Export started asynchronously. Poll status for progress.")
                    .build();
        }

        executeExport(job.id(), request, createdBy);
        return ExportResponse.builder()
                .jobId(job.id())
                .status(ExportStatus.COMPLETED)
                .message("Export completed successfully.")
                .build();
    }

    @Async
    public void executeExportAsync(UUID jobId, ExportRequest request, String createdBy) {
        executeExport(jobId, request, createdBy);
    }

    public void executeExport(UUID jobId, ExportRequest request, String createdBy) {
        ExportPersistencePort port = persistenceRegistry.getPort(request.getWidgetType());
        Instant startedAt = Instant.now();

        try {
            port.updateJob(ExportJobInfo.builder()
                    .id(jobId)
                    .status(ExportStatus.PROCESSING)
                    .startedAt(startedAt)
                    .build());

            // Fetch data
            WidgetData widgetData = dataFetcher.fetchAllData(request);

            // Convert to table format
            WidgetDataTableAdapter adapter = adapterRegistry.getAdapter(widgetData);
            TableExportData tableData = adapter.toTableData(widgetData);

            // Apply column selection
            tableData = applyColumnSelection(tableData, request.getSelectedColumns());

            if (tableData.rows().isEmpty()) {
                throw new ExportException(ExportErrorCode.EXPORT_NO_DATA, "No data available for export");
            }

            // Get widget title
            String widgetTitle = resolveWidgetTitle(request.getWidgetType());

            // Generate file
            ExportMetadata metadata = new ExportMetadata(request.getWidgetType(), widgetTitle, tableData);
            FormatExporter exporter = exporterRegistry.getExporter(request.getFormat());

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            exporter.export(metadata, baos);
            byte[] fileBytes = baos.toByteArray();

            Instant completedAt = Instant.now();
            long durationMs = completedAt.toEpochMilli() - startedAt.toEpochMilli();

            // Store file content
            port.storeFileContent(jobId, fileBytes);

            // Update job
            port.updateJob(ExportJobInfo.builder()
                    .id(jobId)
                    .status(ExportStatus.COMPLETED)
                    .fileSize((long) fileBytes.length)
                    .rowCount(tableData.rows().size())
                    .startedAt(startedAt)
                    .completedAt(completedAt)
                    .durationMs(durationMs)
                    .build());

            // Record history
            port.recordHistory(ExportHistoryInfo.builder()
                    .exportJobId(jobId)
                    .analysisId(request.getAnalysisId())
                    .widgetType(request.getWidgetType())
                    .format(request.getFormat())
                    .status(ExportStatus.COMPLETED)
                    .rowCount(tableData.rows().size())
                    .fileSize((long) fileBytes.length)
                    .durationMs(durationMs)
                    .occurredAt(completedAt)
                    .createdBy(createdBy)
                    .build());

            // Enforce retention
            retentionService.enforceRetention(port, createdBy);

            log.info("Export completed: jobId={}, rows={}, size={}, duration={}ms",
                    jobId, tableData.rows().size(), fileBytes.length, durationMs);

        } catch (RuntimeException e) {
            log.error("Export failed: jobId={}", jobId, e);

            Instant completedAt = Instant.now();
            long durationMs = completedAt.toEpochMilli() - startedAt.toEpochMilli();

            try {
                port.updateJob(ExportJobInfo.builder()
                        .id(jobId)
                        .status(ExportStatus.FAILED)
                        .startedAt(startedAt)
                        .completedAt(completedAt)
                        .durationMs(durationMs)
                        .errorMessage(truncate(e.getMessage(), 2000))
                        .build());

                port.recordHistory(ExportHistoryInfo.builder()
                        .exportJobId(jobId)
                        .analysisId(request.getAnalysisId())
                        .widgetType(request.getWidgetType())
                        .format(request.getFormat())
                        .status(ExportStatus.FAILED)
                        .durationMs(durationMs)
                        .occurredAt(completedAt)
                        .createdBy(createdBy)
                        .errorMessage(truncate(e.getMessage(), 2000))
                        .build());
            } catch (RuntimeException inner) {
                log.error("Failed to update job status after export failure: jobId={}", jobId, inner);
            }

            if (e instanceof ExportException) {
                throw (ExportException) e;
            }
            throw new ExportException(ExportErrorCode.EXPORT_FAILED,
                    "Export failed: " + e.getMessage(), e);
        }
    }

    public ExportStatusResponse getExportStatus(UUID jobId) {
        ExportPersistencePort port = persistenceRegistry.findPortForJob(jobId);
        ExportJobInfo job = port.findJob(jobId)
                .orElseThrow(() -> new ExportException(ExportErrorCode.EXPORT_NOT_FOUND,
                        "Export job not found: " + jobId));

        return ExportStatusResponse.builder()
                .jobId(job.id())
                .status(job.status())
                .format(job.format())
                .fileName(job.fileName())
                .fileSize(job.fileSize())
                .rowCount(job.rowCount())
                .pinned(job.pinned())
                .startedAt(job.startedAt())
                .completedAt(job.completedAt())
                .durationMs(job.durationMs())
                .errorMessage(job.errorMessage())
                .build();
    }

    public ExportDownloadResult downloadExport(UUID jobId) {
        ExportPersistencePort port = persistenceRegistry.findPortForJob(jobId);
        ExportJobInfo job = port.findJob(jobId)
                .orElseThrow(() -> new ExportException(ExportErrorCode.EXPORT_NOT_FOUND,
                        "Export job not found: " + jobId));

        if (job.status() != ExportStatus.COMPLETED) {
            throw new ExportException(ExportErrorCode.EXPORT_FAILED,
                    "Export is not ready for download. Status: " + job.status());
        }

        byte[] content = port.loadFileContent(jobId);
        return new ExportDownloadResult(content, job.fileName(), job.contentType());
    }

    public void togglePin(UUID jobId, boolean pinned) {
        ExportPersistencePort port = persistenceRegistry.findPortForJob(jobId);
        port.togglePin(jobId, pinned);
    }

    public void deleteExport(UUID jobId) {
        ExportPersistencePort port = persistenceRegistry.findPortForJob(jobId);
        port.deleteJob(jobId);
    }

    private TableExportData applyColumnSelection(TableExportData tableData, List<String> selectedColumns) {
        if (CollectionUtils.isEmpty(selectedColumns)) {
            return tableData;
        }

        var filteredColumns = tableData.columns().stream()
                .filter(col -> selectedColumns.contains(col.key()))
                .toList();

        var filteredRows = tableData.rows().stream()
                .map(row -> row.entrySet().stream()
                        .filter(e -> selectedColumns.contains(e.getKey()))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)))
                .toList();

        return new TableExportData(filteredColumns, filteredRows);
    }

    private String resolveWidgetTitle(String widgetType) {
        try {
            var metadata = widgetRegistry.getAvailableWidgets(
                    widgetType.substring(0, widgetType.indexOf('.')));
            return metadata.stream()
                    .filter(m -> widgetType.equals(m.getType()))
                    .map(m -> m.getTitle())
                    .findFirst()
                    .orElse(widgetType);
        } catch (RuntimeException e) {
            return widgetType;
        }
    }

    private String generateFileName(ExportRequest request) {
        String widgetName = request.getWidgetType().replace('.', '_').toLowerCase();
        String timestamp = Instant.now().toString().replaceAll("[:\\-]", "").substring(0, 15);
        return widgetName + "_" + timestamp + request.getFormat().getFileExtension();
    }

    private String serializeFilters(ExportRequest request) {
        try {
            Map<String, Object> filterData = Map.of(
                    "dateRange", Objects.nonNull(request.getDateRange()) ? request.getDateRange() : "",
                    "filters", Objects.nonNull(request.getFilters()) ? request.getFilters() : Map.of(),
                    "sort", Objects.nonNull(request.getSort()) ? request.getSort() : "",
                    "search", Objects.nonNull(request.getSearch()) ? request.getSearch() : ""
            );
            return objectMapper.writeValueAsString(filterData);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize filters for export request", e);
            return "{}";
        }
    }

    private String truncate(String str, int maxLength) {
        if (Objects.isNull(str)) return null;
        return str.length() > maxLength ? str.substring(0, maxLength) : str;
    }
}
