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
        if (pullRequest.getReviews() != null) {
            List<PullRequestReviewJpaEntity> reviewEntities = pullRequest.getReviews().stream()
                    .map(r -> {
                        var re = mapper.toEntity(r);
                        re.setPullRequestId(savedEntity.getId());
                        return re;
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
    public long countByDatasourceId(UUID datasourceId) {
        return pullRequestJpaRepository.countByDatasourceId(datasourceId);
    }

    @Override
    public void deleteByDatasourceId(UUID datasourceId) {
        pullRequestJpaRepository.deleteByDatasourceId(datasourceId);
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
