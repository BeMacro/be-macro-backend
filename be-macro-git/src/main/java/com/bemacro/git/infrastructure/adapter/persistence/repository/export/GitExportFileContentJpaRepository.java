package com.bemacro.git.infrastructure.adapter.persistence.repository.export;

import com.bemacro.git.infrastructure.adapter.persistence.entity.export.GitExportFileContent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface GitExportFileContentJpaRepository extends JpaRepository<GitExportFileContent, UUID> {

    Optional<GitExportFileContent> findByExportJobId(UUID exportJobId);

    void deleteByExportJobId(UUID exportJobId);
}
