package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for commits.
 *
 * @author Ömer Karabaş
 */
@Repository
public interface CommitJpaRepository extends JpaRepository<CommitJpaEntity, String> {

    List<CommitJpaEntity> findByDatasourceId(UUID datasourceId);

    boolean existsBySha(String sha);

    void deleteBySha(String sha);

    void deleteByDatasourceId(UUID datasourceId);
}
