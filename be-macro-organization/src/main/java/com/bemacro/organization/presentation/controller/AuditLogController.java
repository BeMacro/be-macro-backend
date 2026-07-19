package com.bemacro.organization.presentation.controller;

import com.bemacro.common.model.PageResponse;
import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.organization.application.service.AuditLogQueryService;
import com.bemacro.organization.domain.entity.AuditLog;
import com.bemacro.organization.presentation.dto.AuditLogResponse;
import com.bemacro.organization.presentation.mapper.AuditLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogQueryService auditLogQueryService;
    private final AuditLogMapper auditLogMapper;

    @GetMapping
    @RequirePermission("audit.view")
    public ApiResponse<PageResponse<AuditLogResponse>> getByOrganization(
            @RequestParam UUID organizationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PortPage<AuditLog> result = auditLogQueryService.findByOrganizationId(organizationId, PortPageable.of(page, size));
        return ApiResponse.success(PageResponse.from(result, auditLogMapper::toResponse));
    }
}
