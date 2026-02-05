package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestReviewJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.PullRequestDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.DevelopmentAnalysisJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.PullRequestJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.PullRequestReviewJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.specification.PullRequestSpecificationFactory;
import com.bemacro.query.specification.JpaSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PullRequestRepositoryAdapter implements PullRequestRepository {

    private final PullRequestJpaRepository pullRequestJpaRepository;
    private final DevelopmentAnalysisJpaRepository analysisJpaRepository;
    private final PullRequestReviewJpaRepository reviewJpaRepository;
    private final PullRequestDataAccessMapper mapper;

    @Override
    public PullRequest save(PullRequest pullRequest) {
        java.util.UUID datasourceId = analysisJpaRepository.findById(pullRequest.getDevelopmentAnalysisId())
                .map(a -> a.getDatasourceId())
                .orElseThrow(() -> new IllegalStateException(
                        "DevelopmentAnalysis not found: " + pullRequest.getDevelopmentAnalysisId()));

        PullRequestJpaEntity entity = mapper.toEntity(pullRequest, datasourceId);
        PullRequestJpaEntity savedEntity = pullRequestJpaRepository.save(entity);

        if (pullRequest.getReviews() != null && !pullRequest.getReviews().isEmpty()) {
            reviewJpaRepository.deleteByPullRequestId(savedEntity.getId());
            List<PullRequestReviewJpaEntity> reviewEntities = pullRequest.getReviews().stream()
                    .map((PullRequestReview review) -> {
                        PullRequestReviewJpaEntity reviewEntity = mapper.toEntity(review);
                        reviewEntity.setPullRequestId(savedEntity.getId());
                        return reviewEntity;
                    })
                    .collect(Collectors.toList());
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
    public Optional<PullRequest> findByDevelopmentAnalysisIdAndExternalId(UUID analysisId, String externalId) {
        return pullRequestJpaRepository.findByDevelopmentAnalysisIdAndExternalId(analysisId, externalId)
                .map(this::mapToDomainWithReviews);
    }

    @Override
    public Page<PullRequest> find(PullRequestFilterCriteria criteria, Pageable pageable) {
        JpaSpecification<PullRequestJpaEntity> spec = PullRequestSpecificationFactory.toSpecification(criteria);
        Page<PullRequestJpaEntity> entitiesPage = pullRequestJpaRepository.findAll(spec, pageable);
        List<PullRequest> content = entitiesPage.getContent().stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
        return new PageImpl<>(content, pageable, entitiesPage.getTotalElements());
    }

    @Override
    public long count(PullRequestFilterCriteria criteria) {
        JpaSpecification<PullRequestJpaEntity> spec = PullRequestSpecificationFactory.toSpecification(criteria);
        return pullRequestJpaRepository.count(spec);
    }

    @Override
    public List<PullRequest> findByCommitSha(String commitSha) {
        return pullRequestJpaRepository.findByCommitSha(commitSha).stream()
                .map(this::mapToDomainWithReviews)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteByDevelopmentAnalysisId(UUID analysisId) {
        pullRequestJpaRepository.deleteByDevelopmentAnalysisId(analysisId);
    }

    @Override
    public void deleteByDevelopmentAnalysisIdAndTargetRepoFullName(UUID analysisId, String targetRepoFullName) {
        pullRequestJpaRepository.deleteByDevelopmentAnalysisIdAndTargetRepoFullName(analysisId, targetRepoFullName);
    }

    @Override
    public void deleteById(UUID id) {
        reviewJpaRepository.deleteByPullRequestId(id);
        pullRequestJpaRepository.deleteById(id);
    }

    @Override
    public void deleteAll(List<PullRequest> pullRequests) {
        List<UUID> prIds = pullRequests.stream()
                .map(PullRequest::getId)
                .collect(Collectors.toList());
        prIds.forEach(reviewJpaRepository::deleteByPullRequestId);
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
