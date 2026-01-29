package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import org.springframework.data.jpa.domain.Specification;

import java.util.Set;

/**
 * Custom fragment for commit queries that need projection (e.g. only SHAs).
 * Keeps the main repository specification-based; this adds findShas(spec).
 */
public interface CommitJpaRepositoryCustom {

    /**
     * Returns only commit SHAs matching the specification (e.g. for sync).
     */
    Set<String> findShas(Specification<CommitJpaEntity> spec);
}
