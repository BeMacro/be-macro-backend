package com.bemacro.organization.application.port.output;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.organization.domain.entity.AuditLog;

import java.util.UUID;

public interface AuditLogRepository {

    PortPage<AuditLog> findByOrganizationId(UUID organizationId, PortPageable pageable);
}
