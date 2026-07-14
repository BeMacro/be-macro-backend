package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.domain.entity.DatasourceDeletionAudit;

import java.util.List;
import java.util.UUID;

public interface DatasourceDeletionAuditRepository {

    DatasourceDeletionAudit save(DatasourceDeletionAudit audit);

    List<DatasourceDeletionAudit> findAll();
}