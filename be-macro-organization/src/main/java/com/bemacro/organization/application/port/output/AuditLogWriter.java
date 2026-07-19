package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.AuditLog;

public interface AuditLogWriter {

    void write(AuditLog entry);
}
