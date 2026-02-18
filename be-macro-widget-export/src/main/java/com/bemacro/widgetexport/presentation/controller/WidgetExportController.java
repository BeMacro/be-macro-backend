package com.bemacro.widgetexport.presentation.controller;

import com.bemacro.widgetexport.application.model.*;
import com.bemacro.widgetexport.application.service.ExportHistoryQueryService;
import com.bemacro.widgetexport.application.service.WidgetExportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/widget-exports")
@RequiredArgsConstructor
public class WidgetExportController {

    private final WidgetExportService exportService;
    private final ExportHistoryQueryService historyService;

    @PostMapping
    public ResponseEntity<ExportResponse> initiateExport(
            @Valid @RequestBody ExportRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        ExportResponse response = exportService.initiateExport(request, userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{jobId}/status")
    public ResponseEntity<ExportStatusResponse> getExportStatus(@PathVariable UUID jobId) {
        return ResponseEntity.ok(exportService.getExportStatus(jobId));
    }

    @GetMapping("/{jobId}/download")
    public ResponseEntity<byte[]> downloadExport(@PathVariable UUID jobId) {
        ExportDownloadResult result = exportService.downloadExport(jobId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + result.fileName() + "\"")
                .contentType(MediaType.parseMediaType(result.contentType()))
                .contentLength(result.content().length)
                .body(result.content());
    }

    @PatchMapping("/{jobId}/pin")
    public ResponseEntity<Void> togglePin(
            @PathVariable UUID jobId,
            @RequestParam boolean pinned) {
        exportService.togglePin(jobId, pinned);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{jobId}")
    public ResponseEntity<Void> deleteExport(@PathVariable UUID jobId) {
        exportService.deleteExport(jobId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/history")
    public ResponseEntity<Page<ExportHistoryResponse>> getHistory(
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        ExportHistoryFilterRequest filter = ExportHistoryFilterRequest.builder()
                .page(page)
                .size(size)
                .build();
        return ResponseEntity.ok(historyService.getHistory(userId, filter));
    }
}
