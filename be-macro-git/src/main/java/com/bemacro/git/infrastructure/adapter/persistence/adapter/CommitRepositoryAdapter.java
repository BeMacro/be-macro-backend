package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.infrastructure.adapter.persistence.entity.CommitJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChangeJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.CommitDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.CommitJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.DevelopmentAnalysisJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.FileChangeJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.specification.CommitSpecificationFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
    private final DevelopmentAnalysisJpaRepository analysisJpaRepository;
    private final FileChangeJpaRepository fileChangeJpaRepository;
    private final CommitDataAccessMapper mapper;

    @Override
    @Transactional
    public Commit save(Commit commit) {
        log.debug("Saving commit: {}", commit.getId());

        UUID datasourceId = analysisJpaRepository.findById(commit.getDevelopmentAnalysisId())
                .map(a -> a.getDatasourceId())
                .orElseThrow(() -> new IllegalStateException(
                        "DevelopmentAnalysis not found: " + commit.getDevelopmentAnalysisId()));

        CommitJpaEntity commitEntity = mapper.toJpaEntity(commit, datasourceId);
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

        // Cache datasourceId lookups to avoid N+1 queries
        java.util.Map<UUID, UUID> datasourceIdCache = new java.util.HashMap<>();

        java.util.List<CommitJpaEntity> commitEntities = new java.util.ArrayList<>();
        java.util.List<FileChangeJpaEntity> allFileChangeEntities = new java.util.ArrayList<>();

        for (Commit commit : commits) {
            UUID analysisId = commit.getDevelopmentAnalysisId();
            UUID datasourceId = datasourceIdCache.computeIfAbsent(analysisId, id -> analysisJpaRepository.findById(id)
                    .map(a -> a.getDatasourceId())
                    .orElseThrow(() -> new IllegalStateException("DevelopmentAnalysis not found: " + id)));

            commitEntities.add(mapper.toJpaEntity(commit, datasourceId));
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
        return commitJpaRepository.findOne(CommitSpecificationFactory.toSpecification(CommitFilterCriteria.bySha(sha)))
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
    public Page<Commit> find(CommitFilterCriteria criteria, Pageable pageable) {
        Specification<CommitJpaEntity> spec = CommitSpecificationFactory.toSpecification(criteria);
        Pageable effectivePageable = effectivePageable(criteria, pageable);
        Page<CommitJpaEntity> entitiesPage = commitJpaRepository.findAll(spec, effectivePageable);

        if (entitiesPage.isEmpty()) {
            return Page.empty(effectivePageable);
        }

        // Batch fetch file changes for all commits in the page (fixes N+1 problem)
        List<String> shas = entitiesPage.getContent().stream()
                .map(CommitJpaEntity::getSha)
                .collect(Collectors.toList());

        List<FileChangeJpaEntity> allFileChanges = fileChangeJpaRepository.findByCommitShaIn(shas);

        // Group by SHA
        java.util.Map<String, List<FileChangeJpaEntity>> fileChangesBySha = allFileChanges.stream()
                .collect(Collectors.groupingBy(FileChangeJpaEntity::getCommitSha));

        log.info("DEBUG: Fetched {} file changes for {} commits", allFileChanges.size(), shas.size());

        List<Commit> content = entitiesPage.getContent().stream()
                .map(entity -> {
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangesBySha.getOrDefault(entity.getSha(),
                            java.util.Collections.emptyList());

                    if (fileChangeEntities.isEmpty()) {
                        log.warn("DEBUG: No file changes found for commit {}", entity.getSha());
                    } else {
                        log.info("DEBUG: Commit {} has {} file changes", entity.getSha(), fileChangeEntities.size());
                        // Log first file change details
                        if (!fileChangeEntities.get(0).getChangedLines().isEmpty()) {
                            log.info("DEBUG: First file change for commit {} has {} lines", entity.getSha(),
                                    fileChangeEntities.get(0).getChangedLines().size());
                        } else {
                            log.warn("DEBUG: First file change for commit {} has EMPTY lines", entity.getSha());
                        }
                    }

                    List<FileChange> fileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .collect(Collectors.toList());
                    return mapper.toDomain(entity, fileChanges);
                })
                .collect(Collectors.toList());

        return new PageImpl<>(content, effectivePageable, entitiesPage.getTotalElements());
    }

    /**
     * Uses criteria sort when present; otherwise keeps pageable as is (pagination +
     * optional sort).
     */
    private static Pageable effectivePageable(CommitFilterCriteria criteria, Pageable pageable) {
        if (criteria == null) {
            return pageable;
        }
        Sort criteriaSort = criteria.toSort();
        if (criteriaSort.isSorted()) {
            return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), criteriaSort);
        }
        return pageable;
    }

    @Override
    @Transactional(readOnly = true)
    public long count(CommitFilterCriteria criteria) {
        Specification<CommitJpaEntity> spec = CommitSpecificationFactory.toSpecification(criteria);
        return commitJpaRepository.count(spec);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySha(String sha) {
        return commitJpaRepository.exists(CommitSpecificationFactory.toSpecification(CommitFilterCriteria.bySha(sha)));
    }

    @Override
    @Transactional
    public void deleteBySha(String sha) {
        log.debug("Deleting commit: {}", sha);
        commitJpaRepository.findOne(CommitSpecificationFactory.toSpecification(CommitFilterCriteria.bySha(sha)))
                .ifPresent(entity -> {
                    fileChangeJpaRepository.deleteByCommitSha(sha);
                    commitJpaRepository.delete(entity);
                });
    }

    @Override
    @Transactional
    public void deleteByDevelopmentAnalysisId(UUID analysisId) {
        log.debug("Deleting all commits for development analysis: {}", analysisId);
        fileChangeJpaRepository.deleteByDevelopmentAnalysisId(analysisId);
        commitJpaRepository.deleteByDevelopmentAnalysisId(analysisId);
    }

    @Override
    @Transactional
    public void deleteByDevelopmentAnalysisIdAndRepositoryFullName(UUID analysisId, String repositoryFullName) {
        log.debug("Deleting commits for development analysis {} and repo {}", analysisId, repositoryFullName);
        fileChangeJpaRepository.deleteByDevelopmentAnalysisIdAndRepositoryFullName(analysisId, repositoryFullName);
        commitJpaRepository.deleteByDevelopmentAnalysisIdAndRepositoryFullName(analysisId, repositoryFullName);
    }

    @Override
    @Transactional(readOnly = true)
    public long countByRepositoryFullName(String repositoryFullName) {
        return commitJpaRepository.count(CommitSpecificationFactory
                .toSpecification(CommitFilterCriteria.byRepositoryFullName(repositoryFullName)));
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Set<String> findShas(CommitFilterCriteria criteria) {
        return commitJpaRepository.findShas(CommitSpecificationFactory.toSpecification(criteria));
    }

    @Override
    @Transactional(readOnly = true)
    @Deprecated
    public java.util.Set<String> findShasByDevelopmentAnalysisId(UUID analysisId) {
        return findShas(CommitFilterCriteria.byAnalysis(analysisId));
    }

    @Override
    @Transactional(readOnly = true)
    @Deprecated
    public java.util.Set<String> findShasByDevelopmentAnalysisIdAndRepositoryFullName(UUID analysisId,
            String repositoryFullName) {
        return findShas(CommitFilterCriteria.byAnalysisAndRepo(analysisId, repositoryFullName));
    }

    private Commit mapEntityToDomainWithFileChanges(CommitJpaEntity entity) {
        List<FileChangeJpaEntity> fileChangeEntities = fileChangeJpaRepository.findByCommitSha(entity.getSha());
        List<FileChange> fileChanges = fileChangeEntities.stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
        return mapper.toDomain(entity, fileChanges);
    }
}
