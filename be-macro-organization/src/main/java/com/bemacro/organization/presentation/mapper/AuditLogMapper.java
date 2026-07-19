package com.bemacro.organization.presentation.mapper;

import com.bemacro.organization.domain.entity.AuditLog;
import com.bemacro.organization.presentation.dto.AuditLogResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AuditLogMapper {

    AuditLogResponse toResponse(AuditLog auditLog);
}
