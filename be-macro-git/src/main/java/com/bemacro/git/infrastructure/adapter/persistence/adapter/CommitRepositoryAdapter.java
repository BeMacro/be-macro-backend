package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.SortDirection;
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
import com.bemacro.exception.ResourceNotFoundException;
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
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * JPA adapter for {@link CommitRepository}.
 * Persists commits and file changes; query and delete by criteria.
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

        UUID analysisId = commit.getDevelopmentAnalysisId();
        UUID datasourceId = analysisJpaRepository.findById(analysisId)
                .map(analysis -> analysis.getDatasourceId())
                .orElseThrow(() -> new ResourceNotFoundException("DevelopmentAnalysis", analysisId));

        CommitJpaEntity commitEntity = mapper.toJpaEntity(commit, datasourceId);
        commitJpaRepository.save(commitEntity);

        List<FileChange> fileChanges = commit.getFileChanges();
        if (!CollectionUtils.isEmpty(fileChanges)) {
            String commitSha = commit.getId().value();
            List<FileChangeJpaEntity> fileChangeEntities = fileChanges.stream()
                    .map(fileChange -> {
                        fileChange.setCommitSha(commitSha);
                        return mapper.toJpaEntity(fileChange);
                    })
                    .toList();
            fileChangeJpaRepository.saveAll(fileChangeEntities);
        }

        return commit;
    }

    @Override
    @Transactional
    public List<Commit> saveAll(List<Commit> commits) {
        log.debug("Saving {} commits", commits.size());

        java.util.Map<UUID, UUID> datasourceIdByAnalysisId = new java.util.HashMap<>();
        java.util.List<CommitJpaEntity> commitEntities = new java.util.ArrayList<>();
        java.util.List<FileChangeJpaEntity> allFileChangeEntities = new java.util.ArrayList<>();

        for (Commit commit : commits) {
            UUID analysisId = commit.getDevelopmentAnalysisId();
            UUID datasourceId = datasourceIdByAnalysisId.computeIfAbsent(analysisId,
                    id -> analysisJpaRepository.findById(id)
                            .map(analysis -> analysis.getDatasourceId())
                            .orElseThrow(() -> new ResourceNotFoundException("DevelopmentAnalysis", id)));

            commitEntities.add(mapper.toJpaEntity(commit, datasourceId));

            List<FileChange> fileChanges = commit.getFileChanges();
            if (!CollectionUtils.isEmpty(fileChanges)) {
                String commitSha = commit.getId().value();
                for (FileChange fileChange : fileChanges) {
                    fileChange.setCommitSha(commitSha);
                    allFileChangeEntities.add(mapper.toJpaEntity(fileChange));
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
                            .toList();
                    return mapper.toDomain(entity, fileChanges);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public PortPage<Commit> find(CommitFilterCriteria criteria, PortPageable portPageable) {
        Specification<CommitJpaEntity> spec = CommitSpecificationFactory.toSpecification(criteria);
        Pageable effectivePageable = toSpringPageable(criteria, portPageable);
        Page<CommitJpaEntity> entitiesPage = commitJpaRepository.findAll(spec, effectivePageable);

        if (entitiesPage.isEmpty()) {
            return PortPage.<Commit>builder()
                    .content(Collections.emptyList())
                    .page(effectivePageable.getPageNumber())
                    .size(effectivePageable.getPageSize())
                    .totalElements(0)
                    .totalPages(0)
                    .hasNext(false)
                    .hasPrevious(false)
                    .build();
        }

        List<String> commitShas = entitiesPage.getContent().stream()
                .map(CommitJpaEntity::getSha)
                .toList();

        List<FileChangeJpaEntity> allFileChanges = fileChangeJpaRepository.findByCommitShaIn(commitShas);
        java.util.Map<String, List<FileChangeJpaEntity>> fileChangesBySha = allFileChanges.stream()
                .collect(Collectors.groupingBy(FileChangeJpaEntity::getCommitSha));

        List<Commit> content = entitiesPage.getContent().stream()
                .map(entity -> {
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangesBySha.getOrDefault(
                            entity.getSha(), Collections.emptyList());
                    List<FileChange> domainFileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .toList();
                    return mapper.toDomain(entity, domainFileChanges);
                })
                .toList();

        return PortPage.from(new PageImpl<>(content, effectivePageable, entitiesPage.getTotalElements()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commit> findAll(CommitFilterCriteria criteria) {
        return find(criteria, PortPageable.unpaged()).getContent();
    }

    /**
     * Builds a Spring Pageable from the port pageable, applying criteria sort when present.
     * Criteria sort takes precedence over port pageable sort (preserves original behavior).
     */
    private static Pageable toSpringPageable(CommitFilterCriteria criteria, PortPageable portPageable) {
        Sort criteriaSort = criteriaToSpringSort(criteria);
        if (criteriaSort != null && criteriaSort.isSorted()) {
            return PageRequest.of(portPageable.getPage(), portPageable.getSize(), criteriaSort);
        }
        Sort portSort = portPageableToSpringSort(portPageable);
        if (portSort != null && portSort.isSorted()) {
            return PageRequest.of(portPageable.getPage(), portPageable.getSize(), portSort);
        }
        return PageRequest.of(portPageable.getPage(), portPageable.getSize());
    }

    /**
     * Builds Spring Sort from criteria sort fields, or null if not set.
     */
    private static Sort criteriaToSpringSort(CommitFilterCriteria criteria) {
        if (Objects.isNull(criteria) || StringUtils.isBlank(criteria.getSortBy())) {
            return null;
        }
        Sort.Direction direction = "DESC".equalsIgnoreCase(criteria.getSortDirection())
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, criteria.getSortBy());
    }

    /**
     * Converts PortPageable sort to Spring Sort, or null if unsorted.
     */
    private static Sort portPageableToSpringSort(PortPageable portPageable) {
        if (portPageable == null || !portPageable.isSorted()) {
            return null;
        }
        Sort.Direction direction = portPageable.getSortDirection() == SortDirection.DESC
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, portPageable.getSortField());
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
    @Transactional(readOnly = true)
    public java.util.Set<String> findShas(CommitFilterCriteria criteria) {
        return commitJpaRepository.findShas(CommitSpecificationFactory.toSpecification(criteria));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Commit> findCommitsNeedingMetricsCalculation(UUID developmentAnalysisId, String expectedConfigHash, int limit) {
        log.debug("Finding commits needing metrics calculation for analysis: {}, configHash: {}, limit: {}",
                developmentAnalysisId, expectedConfigHash, limit);

        List<CommitJpaEntity> entities = commitJpaRepository.findCommitsNeedingMetricsCalculation(
                developmentAnalysisId,
                expectedConfigHash,
                PageRequest.of(0, limit));

        if (entities.isEmpty()) {
            return Collections.emptyList();
        }

        // Fetch file changes for all commits
        List<String> commitShas = entities.stream()
                .map(CommitJpaEntity::getSha)
                .toList();

        List<FileChangeJpaEntity> allFileChanges = fileChangeJpaRepository.findByCommitShaIn(commitShas);
        java.util.Map<String, List<FileChangeJpaEntity>> fileChangesBySha = allFileChanges.stream()
                .collect(Collectors.groupingBy(FileChangeJpaEntity::getCommitSha));

        return entities.stream()
                .map(entity -> {
                    List<FileChangeJpaEntity> fileChangeEntities = fileChangesBySha.getOrDefault(
                            entity.getSha(), Collections.emptyList());
                    List<FileChange> domainFileChanges = fileChangeEntities.stream()
                            .map(mapper::toDomain)
                            .toList();
                    return mapper.toDomain(entity, domainFileChanges);
                })
                .toList();
    }
}
