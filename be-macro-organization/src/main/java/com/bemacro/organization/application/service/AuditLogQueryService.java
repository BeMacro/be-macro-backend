package com.bemacro.organization.application.service;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.organization.application.port.output.AuditLogRepository;
import com.bemacro.organization.domain.entity.AuditLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogQueryService {

    private final AuditLogRepository auditLogRepository;

    public PortPage<AuditLog> findByOrganizationId(UUID organizationId, PortPageable pageable) {
        return auditLogRepository.findByOrganizationId(organizationId, pageable);
    }
}
