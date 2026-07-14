package com.bemacro.git.infrastructure.adapter.persistence.repository.export;

import com.bemacro.git.infrastructure.adapter.persistence.entity.export.GitExportHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GitExportHistoryJpaRepository extends JpaRepository<GitExportHistory, UUID> {

    Page<GitExportHistory> findByCreatedBy(String createdBy, Pageable pageable);
}
