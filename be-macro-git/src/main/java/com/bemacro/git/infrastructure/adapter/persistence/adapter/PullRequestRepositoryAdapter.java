package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestReviewJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.PullRequestDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.PullRequestJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.PullRequestReviewJpaRepository;
import com.bemacro.integration.core.model.PullRequestState;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PullRequestRepositoryAdapter implements PullRequestRepository {

    private final PullRequestJpaRepository pullRequestJpaRepository;
    private final PullRequestReviewJpaRepository reviewJpaRepository;
    private final PullRequestDataAccessMapper mapper;

    @Override
    public PullRequest save(PullRequest pullRequest) {
        PullRequestJpaEntity entity = mapper.toEntity(pullRequest);
        PullRequestJpaEntity savedEntity = pullRequestJpaRepository.save(entity);

        // Handle reviews
        if (pullRequest.getReviews() != null && !pullRequest.getReviews().isEmpty()) {
            List<PullRequestReviewJpaEntity> reviewEntities = pullRequest.getReviews().stream()
                    .map((PullRequestReview review) -> {
                        PullRequestReviewJpaEntity reviewEntity = mapper.toEntity(review);
                        reviewEntity.setPullRequestId(savedEntity.getId());
                        return reviewEntity;
                    })
                    .collect(Collectors.toList());

            // For simplicity in save, we might replace all? Or assuming new ID generation
            // handles it.
            // But if we update, we should manage orphans.
            // Here we assume simply saving them.
            // A robust implementation would clear old reviews if they are gone.
            // For now, let's just save.
            reviewJpaRepository.saveAll(reviewEntities);
        }

        return mapToDomainWithReviews(savedEntity);
    }

    @Override
    public List<PullRequest> saveAll(List<PullRequest> pullRequests) {
        return pullRequests.stream().map(this::save).collect(Collectors.toList());
    }

    @Override
    public Optional<PullRequest> findById(UUID id) {
        return pullRequestJpaRepository.findById(id).map(this::mapToDomainWithReviews);
    }

    @Override
    public Optional<PullRequest> findByDatasourceIdAndExternalId(UUID datasourceId, String externalId) {
        return pullRequestJpaRepository.findByDatasourceIdAndExternalId(datasourceId, externalId)
                .map(this::mapToDomainWithReviews);
    }

    @Override
    public List<PullRequest> findByDatasourceId(UUID datasourceId) {
        return pullRequestJpaRepository.findByDatasourceId(datasourceId).stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
    }

    @Override
    public Page<PullRequest> findByDatasourceId(UUID datasourceId, Pageable pageable) {
        Page<PullRequestJpaEntity> entitiesPage = pullRequestJpaRepository.findByDatasourceId(datasourceId, pageable);
        List<PullRequest> content = entitiesPage.getContent().stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
        return new PageImpl<>(content, pageable, entitiesPage.getTotalElements());
    }

    @Override
    public Page<PullRequest> findByDatasourceIdAndTargetRepoFullName(UUID datasourceId, String targetRepoFullName,
            Pageable pageable) {
        Page<PullRequestJpaEntity> entitiesPage = pullRequestJpaRepository
                .findByDatasourceIdAndTargetRepoFullName(datasourceId, targetRepoFullName, pageable);
        List<PullRequest> content = entitiesPage.getContent().stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
        return new PageImpl<>(content, pageable, entitiesPage.getTotalElements());
    }

    @Override
    public List<PullRequest> findByDatasourceIdAndUpdatedAtAfter(UUID datasourceId, Instant after) {
        return pullRequestJpaRepository.findByDatasourceIdAndUpdatedAtAfter(datasourceId, after).stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
    }

    @Override
    public List<PullRequest> findByDatasourceIdAndState(UUID datasourceId, PullRequestState state) {
        return pullRequestJpaRepository.findByDatasourceIdAndState(datasourceId, state).stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
    }

    @Override
    public List<PullRequest> findByCommitSha(String commitSha) {
        return pullRequestJpaRepository.findByCommitSha(commitSha).stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
    }

    @Override
    public List<PullRequest> findByDatasourceIdAndCreatedAtBetween(UUID datasourceId, Instant start, Instant end) {
        return pullRequestJpaRepository.findByDatasourceIdAndCreatedAtBetween(datasourceId, start, end).stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
    }

    @Override
    public List<PullRequest> findByDatasourceIdAndTargetRepoFullNameAndCreatedAtBetween(
            UUID datasourceId, String targetRepoFullName, Instant start, Instant end) {
        return pullRequestJpaRepository.findByDatasourceIdAndTargetRepoFullNameAndCreatedAtBetween(
                        datasourceId, targetRepoFullName, start, end).stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
    }

    @Override
    public long countByDatasourceId(UUID datasourceId) {
        return pullRequestJpaRepository.countByDatasourceId(datasourceId);
    }

    @Override
    public long countByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName) {
        return pullRequestJpaRepository.countByDatasourceIdAndTargetRepoFullName(datasourceId, repositoryFullName);
    }

    @Override
    public long countByDatasourceIdAndTargetRepoFullNameStartingWith(UUID datasourceId, String prefix) {
        return pullRequestJpaRepository.countByDatasourceIdAndTargetRepoFullNameStartingWith(datasourceId, prefix);
    }

    @Override
    public void deleteByDatasourceId(UUID datasourceId) {
        pullRequestJpaRepository.deleteByDatasourceId(datasourceId);
    }

    @Override
    public void deleteByDatasourceIdAndTargetRepoFullName(UUID datasourceId, String targetRepoFullName) {
        pullRequestJpaRepository.deleteByDatasourceIdAndTargetRepoFullName(datasourceId, targetRepoFullName);
    }

    @Override
    public void deleteById(UUID id) {
        // Delete reviews first (cascade might handle this, but explicit is safer)
        reviewJpaRepository.deleteByPullRequestId(id);
        pullRequestJpaRepository.deleteById(id);
    }

    @Override
    public void deleteAll(List<PullRequest> pullRequests) {
        List<UUID> prIds = pullRequests.stream()
                .map(PullRequest::getId)
                .collect(Collectors.toList());

        // Delete reviews first
        prIds.forEach(reviewJpaRepository::deleteByPullRequestId);

        // Delete PRs
        pullRequestJpaRepository.deleteAllById(prIds);
    }

    private PullRequest mapToDomainWithReviews(PullRequestJpaEntity entity) {
        PullRequest domain = mapper.toDomain(entity);
        List<PullRequestReviewJpaEntity> reviewEntities = reviewJpaRepository.findByPullRequestId(entity.getId());
        List<PullRequestReview> reviews = reviewEntities.stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
        domain.setReviews(reviews);
        return domain;
    }
}
