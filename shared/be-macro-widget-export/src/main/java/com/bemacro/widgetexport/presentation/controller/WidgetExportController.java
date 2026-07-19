package com.bemacro.widgetexport.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.common.model.PageResponse;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.widgetexport.application.model.*;
import com.bemacro.widgetexport.application.service.ExportHistoryQueryService;
import com.bemacro.widgetexport.application.service.WidgetExportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
    private final CurrentUserProvider currentUserProvider;

    private String resolveUserId() {
        return currentUserProvider.getCurrentUser()
                .map(u -> u.getId().toString())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "error.authenticationRequired"));
    }

    @PostMapping
    @RequirePermission("widget.view")
    public ApiResponse<ExportResponse> initiateExport(
            @Valid @RequestBody ExportRequest request) {
        ExportResponse response = exportService.initiateExport(request, resolveUserId());
        return ApiResponse.success(response);
    }

    @GetMapping("/{jobId}/status")
    @RequirePermission("widget.view")
    public ApiResponse<ExportStatusResponse> getExportStatus(@PathVariable UUID jobId) {
        return ApiResponse.success(exportService.getExportStatus(jobId));
    }

    @GetMapping("/{jobId}/download")
    @RequirePermission("widget.view")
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
    @RequirePermission("widget.manage")
    public ResponseEntity<Void> togglePin(
            @PathVariable UUID jobId,
            @RequestParam boolean pinned) {
        exportService.togglePin(jobId, pinned);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{jobId}")
    @RequirePermission("widget.manage")
    public ResponseEntity<Void> deleteExport(@PathVariable UUID jobId) {
        exportService.deleteExport(jobId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/history")
    @RequirePermission("widget.view")
    public ApiResponse<PageResponse<ExportHistoryResponse>> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        ExportHistoryFilterRequest filter = ExportHistoryFilterRequest.builder()
                .page(page)
                .size(size)
                .build();
        return ApiResponse.success(PageResponse.from(historyService.getHistory(resolveUserId(), filter)));
    }
}
