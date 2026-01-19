package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.domain.entity.DatasourceDeletionAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DatasourceDeletionAuditRepository extends JpaRepository<DatasourceDeletionAudit, UUID> {
}
