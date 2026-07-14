package com.bemacro.git.infrastructure.adapter.persistence.repository.export;

import com.bemacro.git.infrastructure.adapter.persistence.entity.export.GitExportFileContent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface GitExportFileContentJpaRepository extends JpaRepository<GitExportFileContent, UUID> {

    Optional<GitExportFileContent> findByExportJobId(UUID exportJobId);

    void deleteByExportJobId(UUID exportJobId);
}
