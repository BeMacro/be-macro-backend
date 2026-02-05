package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.FileChurnMetrics;
import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChurnMetricsJpaEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mapper for FileChurnMetrics between domain and JPA entity.
 *
 * @author Ömer Karabaş
 */
@Component
public class FileChurnMetricsDataAccessMapper {

    public FileChurnMetrics toDomain(FileChurnMetricsJpaEntity entity) {
        if (entity == null) {
            return null;
        }

        return FileChurnMetrics.builder()
                .id(entity.getId())
                .analysisId(entity.getAnalysisId())
                .filePath(entity.getFilePath())
                .periodStart(entity.getPeriodStart())
                .periodEnd(entity.getPeriodEnd())
                .changeCount(entity.getChangeCount())
                .uniqueAuthors(entity.getUniqueAuthors())
                .linesChanged(entity.getLinesChanged())
                .riskLevel(entity.getRiskLevel())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    public FileChurnMetricsJpaEntity toEntity(FileChurnMetrics domain) {
        if (domain == null) {
            return null;
        }

        return FileChurnMetricsJpaEntity.builder()
                .id(domain.getId() != null ? domain.getId() : UUID.randomUUID())
                .analysisId(domain.getAnalysisId())
                .filePath(domain.getFilePath())
                .periodStart(domain.getPeriodStart())
                .periodEnd(domain.getPeriodEnd())
                .changeCount(domain.getChangeCount())
                .uniqueAuthors(domain.getUniqueAuthors())
                .linesChanged(domain.getLinesChanged())
                .riskLevel(domain.getRiskLevel())
                .createdAt(domain.getCreatedAt())
                .build();
    }
}
