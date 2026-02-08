package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.PrBottleneck;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PrBottleneckJpaEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mapper for PrBottleneck between domain and JPA entity.
 *
 * @author Ömer Karabaş
 */
@Component
public class PrBottleneckDataAccessMapper {

    public PrBottleneck toDomain(PrBottleneckJpaEntity entity) {
        if (entity == null) {
            return null;
        }

        return PrBottleneck.builder()
                .id(entity.getId())
                .prId(entity.getPrId())
                .bottleneckType(entity.getBottleneckType())
                .severity(entity.getSeverity())
                .totalCommits(entity.getTotalCommits())
                .affectedCommits(entity.getAffectedCommits())
                .affectedPercentage(entity.getAffectedPercentage())
                .affectedCommitShas(entity.getAffectedCommitShas())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public PrBottleneckJpaEntity toEntity(PrBottleneck domain) {
        if (domain == null) {
            return null;
        }

        return PrBottleneckJpaEntity.builder()
                .id(domain.getId() != null ? domain.getId() : UUID.randomUUID())
                .prId(domain.getPrId())
                .bottleneckType(domain.getBottleneckType())
                .severity(domain.getSeverity())
                .totalCommits(domain.getTotalCommits())
                .affectedCommits(domain.getAffectedCommits())
                .affectedPercentage(domain.getAffectedPercentage())
                .affectedCommitShas(domain.getAffectedCommitShas())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }
}
