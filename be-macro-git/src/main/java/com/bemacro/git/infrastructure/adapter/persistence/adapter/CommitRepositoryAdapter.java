package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChangeJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.CommitDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.CommitJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.FileChangeJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Adapter implementing CommitRepository port using JPA.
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

    @Override
    @Transactional
    public Commit save(Commit commit) {
        log.debug("Saving commit: {}", commit.getId());

        // Save commit
        CommitJpaEntity commitEntity = mapper.toJpaEntity(commit);
        commitJpaRepository.save(commitEntity);

        // Save file changes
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
        List<CommitJpaEntity> entities = commitJpaRepository.findByDatasourceId(datasourceId);

        return entities.stream()
                .map(entity -> {
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangeJpaRepository
                            .findByCommitSha(entity.getSha());
                    List<FileChange> fileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .collect(Collectors.toList());
                    return mapper.toDomain(entity, fileChanges);
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Commit> findByDatasourceId(UUID datasourceId, Pageable pageable) {
        Page<CommitJpaEntity> entitiesPage = commitJpaRepository.findByDatasourceId(datasourceId, pageable);

        List<Commit> content = entitiesPage.getContent().stream()
                .map(entity -> {
                    // Note: For pagination performance, we might want to reconsider pre-fetching
                    // all file changes
                    // or fetch them eagerly in query. N+1 issue here if page size is large.
                    // For now, keeping consistent with non-paged version.
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangeJpaRepository
                            .findByCommitSha(entity.getSha());
                    List<FileChange> fileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .collect(Collectors.toList());
                    return mapper.toDomain(entity, fileChanges);
                })
                .collect(Collectors.toList());

        return new PageImpl<>(content, pageable, entitiesPage.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Commit> findByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName,
            Pageable pageable) {
        Page<CommitJpaEntity> entitiesPage = commitJpaRepository.findByDatasourceIdAndRepositoryFullName(datasourceId,
                repositoryFullName, pageable);

        List<Commit> content = entitiesPage.getContent().stream()
                .map(entity -> {
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangeJpaRepository
                            .findByCommitSha(entity.getSha());
                    List<FileChange> fileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .collect(Collectors.toList());
                    return mapper.toDomain(entity, fileChanges);
                })
                .collect(Collectors.toList());

        return new PageImpl<>(content, pageable, entitiesPage.getTotalElements());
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
        // Delete file changes first to avoid FK constraint violations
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
        return commitJpaRepository.countByDatasourceIdAndRepositoryFullName(datasourceId, repositoryFullName);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByDatasourceIdAndRepositoryFullNameStartingWith(UUID datasourceId, String prefix) {
        return commitJpaRepository.countByDatasourceIdAndRepositoryFullNameStartingWith(datasourceId, prefix);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Set<String> findShasByDatasourceId(UUID datasourceId) {
        return commitJpaRepository.findShasByDatasourceId(datasourceId);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Set<String> findShasByDatasourceIdAndRepositoryFullName(UUID datasourceId,
            String repositoryFullName) {
        return commitJpaRepository.findShasByDatasourceIdAndRepositoryFullName(datasourceId, repositoryFullName);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commit> findByDevelopmentAnalysisIdAndDateRange(UUID analysisId, Instant startDate, Instant endDate) {
        List<CommitJpaEntity> entities = commitJpaRepository.findByDevelopmentAnalysisIdAndAuthorDateBetween(
                analysisId, startDate, endDate);

        return entities.stream()
                .map(entity -> {
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangeJpaRepository
                            .findByCommitSha(entity.getSha());
                    List<FileChange> fileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .collect(Collectors.toList());
                    return mapper.toDomain(entity, fileChanges);
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commit> findByDevelopmentAnalysisId(UUID analysisId) {
        List<CommitJpaEntity> entities = commitJpaRepository.findByDevelopmentAnalysisId(analysisId);

        return entities.stream()
                .map(entity -> {
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangeJpaRepository
                            .findByCommitSha(entity.getSha());
                    List<FileChange> fileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .collect(Collectors.toList());
                    return mapper.toDomain(entity, fileChanges);
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commit> findByAnalysisIdAndAuthorDateBetween(UUID analysisId, Instant start, Instant end) {
        List<CommitJpaEntity> entities = commitJpaRepository.findByDevelopmentAnalysisIdAndAuthorDateBetween(
                analysisId, start, end);

        return entities.stream()
                .map(entity -> {
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangeJpaRepository
                            .findByCommitSha(entity.getSha());
                    List<FileChange> fileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .collect(Collectors.toList());
                    return mapper.toDomain(entity, fileChanges);
                })
                .collect(Collectors.toList());
    }
}
