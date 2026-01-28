package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.constants.CommitField;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChangeJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.CommitDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.CommitJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.FileChangeJpaRepository;
import com.bemacro.lib.query.model.QueryOperator;
import com.bemacro.lib.query.model.SearchCriteria;
import com.bemacro.lib.query.service.QueryBuilder;
import com.querydsl.core.types.Predicate;
import com.querydsl.core.types.dsl.PathBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Adapter implementing CommitRepository port using JPA and QueryDSL.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CommitRepositoryAdapter implements CommitRepository {

    private final CommitJpaRepository commitJpaRepository;
    private final FileChangeJpaRepository fileChangeJpaRepository;
    private final CommitDataAccessMapper mapper;
    private final QueryBuilder queryBuilder;

    @Override
    @Transactional
    public Commit save(Commit commit) {
        log.debug("Saving commit: {}", commit.getId());

        CommitJpaEntity commitEntity = mapper.toJpaEntity(commit);
        commitJpaRepository.save(commitEntity);

        if (commit.getFileChanges() != null && !commit.getFileChanges().isEmpty()) {
            List<FileChangeJpaEntity> fileChangeEntities = commit.getFileChanges().stream()
                    .map(fc -> {
                        fc.setCommitSha(commit.getId().value());
                        return mapper.toJpaEntity(fc);
                    })
                    .collect(Collectors.toList());
            fileChangeJpaRepository.saveAll(fileChangeEntities);
        }

        return commit;
    }

    @Override
    @Transactional
    public List<Commit> saveAll(List<Commit> commits) {
        log.debug("Saving {} commits", commits.size());

        List<CommitJpaEntity> commitEntities = new ArrayList<>();
        List<FileChangeJpaEntity> allFileChangeEntities = new ArrayList<>();

        for (Commit commit : commits) {
            commitEntities.add(mapper.toJpaEntity(commit));

            if (commit.getFileChanges() != null) {
                for (FileChange fc : commit.getFileChanges()) {
                    fc.setCommitSha(commit.getId().value());
                    allFileChangeEntities.add(mapper.toJpaEntity(fc));
                }
            }
        }

        commitJpaRepository.saveAll(commitEntities);
        fileChangeJpaRepository.saveAll(allFileChangeEntities);

        return commits;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Commit> findBySha(String sha) {
        return commitJpaRepository.findById(sha)
                .map(entity -> {
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangeJpaRepository.findByCommitSha(sha);
                    List<FileChange> fileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .collect(Collectors.toList());
                    return mapper.toDomain(entity, fileChanges);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commit> findByDatasourceId(UUID datasourceId) {
        List<SearchCriteria> criteria = List.of(
                SearchCriteria.builder().key(CommitField.DATASOURCE_ID).operation(QueryOperator.EQ).value(datasourceId).build()
        );
        return findAll(criteria);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Commit> findByDatasourceId(UUID datasourceId, Pageable pageable) {
        List<SearchCriteria> criteria = List.of(
                SearchCriteria.builder().key(CommitField.DATASOURCE_ID).operation(QueryOperator.EQ).value(datasourceId).build()
        );
        return findAll(criteria, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Commit> findByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName, Pageable pageable) {
        List<SearchCriteria> criteria = List.of(
                SearchCriteria.builder().key(CommitField.DATASOURCE_ID).operation(QueryOperator.EQ).value(datasourceId).build(),
                SearchCriteria.builder().key(CommitField.REPOSITORY_FULL_NAME).operation(QueryOperator.EQ).value(repositoryFullName).build()
        );
        return findAll(criteria, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySha(String sha) {
        return commitJpaRepository.existsBySha(sha);
    }

    @Override
    @Transactional
    public void deleteBySha(String sha) {
        log.debug("Deleting commit: {}", sha);
        fileChangeJpaRepository.deleteByCommitSha(sha);
        commitJpaRepository.deleteBySha(sha);
    }

    @Override
    @Transactional
    public void deleteByDatasourceId(UUID datasourceId) {
        log.debug("Deleting all commits for datasource: {}", datasourceId);
        fileChangeJpaRepository.deleteByDatasourceId(datasourceId);
        commitJpaRepository.deleteByDatasourceId(datasourceId);
    }

    @Override
    @Transactional
    public void deleteByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName) {
        log.debug("Deleting commits for datasource {} and repo {}", datasourceId, repositoryFullName);
        fileChangeJpaRepository.deleteByDatasourceIdAndRepositoryFullName(datasourceId, repositoryFullName);
        commitJpaRepository.deleteByDatasourceIdAndRepositoryFullName(datasourceId, repositoryFullName);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByRepositoryFullName(String repositoryFullName) {
        return commitJpaRepository.countByRepositoryFullName(repositoryFullName);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByDatasourceId(UUID datasourceId) {
        return commitJpaRepository.countByDatasourceId(datasourceId);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName) {
        List<SearchCriteria> criteria = List.of(
                SearchCriteria.builder().key(CommitField.DATASOURCE_ID).operation(QueryOperator.EQ).value(datasourceId).build(),
                SearchCriteria.builder().key(CommitField.REPOSITORY_FULL_NAME).operation(QueryOperator.EQ).value(repositoryFullName).build()
        );
        return count(criteria);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByDatasourceIdAndRepositoryFullNameStartingWith(UUID datasourceId, String prefix) {
        List<SearchCriteria> criteria = List.of(
                SearchCriteria.builder().key(CommitField.DATASOURCE_ID).operation(QueryOperator.EQ).value(datasourceId).build(),
                SearchCriteria.builder().key(CommitField.REPOSITORY_FULL_NAME).operation(QueryOperator.LIKE).value(prefix).build()
        );
        return count(criteria);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Set<String> findShasByDatasourceId(UUID datasourceId) {
        return commitJpaRepository.findShasByDatasourceId(datasourceId);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Set<String> findShasByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName) {
        return commitJpaRepository.findShasByDatasourceIdAndRepositoryFullName(datasourceId, repositoryFullName);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commit> findByDevelopmentAnalysisIdAndDateRange(UUID analysisId, Instant startDate, Instant endDate) {
        List<SearchCriteria> criteria = List.of(
                SearchCriteria.builder().key(CommitField.DEVELOPMENT_ANALYSIS_ID).operation(QueryOperator.EQ).value(analysisId).build(),
                SearchCriteria.builder().key(CommitField.AUTHOR_DATE).operation(QueryOperator.BETWEEN).value(Arrays.asList(startDate, endDate)).build()
        );
        return findAll(criteria);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commit> findByDevelopmentAnalysisId(UUID analysisId) {
        return commitJpaRepository.findByDevelopmentAnalysisId(analysisId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commit> findByAnalysisIdAndAuthorDateBetween(UUID analysisId, Instant start, Instant end) {
        return findByDevelopmentAnalysisIdAndDateRange(analysisId, start, end);
    }

    // ================= HELPER METHODS =================

    private List<Commit> findAll(List<SearchCriteria> criteriaList) {
        PathBuilder<CommitJpaEntity> entityPath = new PathBuilder<>(CommitJpaEntity.class, "commitJpaEntity");
        Predicate predicate = queryBuilder.build(criteriaList, entityPath);

        List<CommitJpaEntity> entities = new ArrayList<>();
        commitJpaRepository.findAll(predicate).forEach(entities::add);

        return entities.stream().map(this::mapToDomain).collect(Collectors.toList());
    }

    private Page<Commit> findAll(List<SearchCriteria> criteriaList, Pageable pageable) {
        PathBuilder<CommitJpaEntity> entityPath = new PathBuilder<>(CommitJpaEntity.class, "commitJpaEntity");
        Predicate predicate = queryBuilder.build(criteriaList, entityPath);

        Page<CommitJpaEntity> entitiesPage = commitJpaRepository.findAll(predicate, pageable);
        List<Commit> content = entitiesPage.getContent().stream().map(this::mapToDomain).collect(Collectors.toList());

        return new PageImpl<>(content, pageable, entitiesPage.getTotalElements());
    }

    private long count(List<SearchCriteria> criteriaList) {
        PathBuilder<CommitJpaEntity> entityPath = new PathBuilder<>(CommitJpaEntity.class, "commitJpaEntity");
        Predicate predicate = queryBuilder.build(criteriaList, entityPath);
        return commitJpaRepository.count(predicate);
    }

    private Commit mapToDomain(CommitJpaEntity entity) {
        List<FileChangeJpaEntity> fileChangeEntities = fileChangeJpaRepository.findByCommitSha(entity.getSha());
        List<FileChange> fileChanges = fileChangeEntities.stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
        return mapper.toDomain(entity, fileChanges);
    }
}
