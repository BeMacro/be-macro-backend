package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * JPA Repository for CommitJpaEntity.
 */
@Repository
public interface CommitJpaRepository extends JpaRepository<CommitJpaEntity, String> {

        List<CommitJpaEntity> findByDatasourceId(UUID datasourceId);

        Page<CommitJpaEntity> findByDatasourceId(UUID datasourceId, Pageable pageable);

        Page<CommitJpaEntity> findByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName,
                        Pageable pageable);

        List<CommitJpaEntity> findByRepositoryFullName(String repositoryFullName);

        boolean existsBySha(String sha);

        void deleteBySha(String sha);

        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.transaction.annotation.Transactional
        @org.springframework.data.jpa.repository.Query("DELETE FROM CommitJpaEntity c WHERE c.datasourceId = :datasourceId AND c.repositoryFullName = :repositoryFullName")
        void deleteByDatasourceIdAndRepositoryFullName(
                        @org.springframework.data.repository.query.Param("datasourceId") UUID datasourceId,
                        @org.springframework.data.repository.query.Param("repositoryFullName") String repositoryFullName);

        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.transaction.annotation.Transactional
        @org.springframework.data.jpa.repository.Query("DELETE FROM CommitJpaEntity c WHERE c.datasourceId = :datasourceId")
        void deleteByDatasourceId(@org.springframework.data.repository.query.Param("datasourceId") UUID datasourceId);

        /**
         * Counts commits by repository full name.
         */
        long countByRepositoryFullName(String repositoryFullName);

        /**
         * Counts commits by datasource ID.
         */
        long countByDatasourceId(UUID datasourceId);

        /**
         * Counts commits by datasource ID and repository full name.
         */
        long countByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName);

        long countByDatasourceIdAndRepositoryFullNameStartingWith(UUID datasourceId, String prefix);

        /**
         * Finds all commit SHAs for a datasource (for incremental sync).
         * Uses projection to minimize memory usage.
         */
        @org.springframework.data.jpa.repository.Query("SELECT c.sha FROM CommitJpaEntity c WHERE c.datasourceId = :datasourceId")
        java.util.Set<String> findShasByDatasourceId(
                        @org.springframework.data.repository.query.Param("datasourceId") UUID datasourceId);

        /**
         * Finds all commit SHAs for a datasource and repository.
         */
        @org.springframework.data.jpa.repository.Query("SELECT c.sha FROM CommitJpaEntity c WHERE c.datasourceId = :datasourceId AND c.repositoryFullName = :repositoryFullName")
        java.util.Set<String> findShasByDatasourceIdAndRepositoryFullName(
                        @org.springframework.data.repository.query.Param("datasourceId") UUID datasourceId,
                        @org.springframework.data.repository.query.Param("repositoryFullName") String repositoryFullName);

        /**
         * Finds commits by development analysis ID and date range.
         */
        List<CommitJpaEntity> findByDevelopmentAnalysisIdAndAuthorDateBetween(
                        UUID developmentAnalysisId, Instant startDate, Instant endDate);

        /**
         * Finds commits by development analysis ID.
         */
        List<CommitJpaEntity> findByDevelopmentAnalysisId(UUID developmentAnalysisId);
}
