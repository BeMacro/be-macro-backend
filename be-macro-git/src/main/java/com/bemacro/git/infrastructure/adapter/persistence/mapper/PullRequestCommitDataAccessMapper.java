package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.PullRequestCommit;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestCommitJpaEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mapper for PullRequestCommit between domain and JPA entity.
 *
 * @author Ömer Karabaş
 */
@Component
public class PullRequestCommitDataAccessMapper {

    public PullRequestCommit toDomain(PullRequestCommitJpaEntity entity) {
        if (entity == null) {
            return null;
        }

        return PullRequestCommit.builder()
                .id(entity.getId())
                .prId(entity.getPrId())
                .commitSha(entity.getCommitSha())
                .orderIndex(entity.getOrderIndex())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    public PullRequestCommitJpaEntity toEntity(PullRequestCommit domain) {
        if (domain == null) {
            return null;
        }

        return PullRequestCommitJpaEntity.builder()
                .id(domain.getId() != null ? domain.getId() : UUID.randomUUID())
                .prId(domain.getPrId())
                .commitSha(domain.getCommitSha())
                .orderIndex(domain.getOrderIndex())
                .createdAt(domain.getCreatedAt())
                .updatedAt(domain.getUpdatedAt())
                .build();
    }
}
