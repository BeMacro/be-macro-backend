package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.SortDirection;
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
import com.bemacro.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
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
        UUID analysisId = pullRequest.getDevelopmentAnalysisId();
        UUID datasourceId = analysisJpaRepository.findById(analysisId)
                .map(analysis -> analysis.getDatasourceId())
                .orElseThrow(() -> new ResourceNotFoundException("DevelopmentAnalysis", analysisId));

        PullRequestJpaEntity entity = mapper.toEntity(pullRequest, datasourceId);
        PullRequestJpaEntity savedEntity = pullRequestJpaRepository.save(entity);

        List<PullRequestReview> reviews = pullRequest.getReviews();
        if (!CollectionUtils.isEmpty(reviews)) {
            reviewJpaRepository.deleteByPullRequestId(savedEntity.getId());
            List<PullRequestReviewJpaEntity> reviewEntities = reviews.stream()
                    .map(review -> {
                        PullRequestReviewJpaEntity reviewEntity = mapper.toEntity(review);
                        reviewEntity.setPullRequestId(savedEntity.getId());
                        return reviewEntity;
                    })
                    .toList();
            reviewJpaRepository.saveAll(reviewEntities);
        }

        return mapToDomainWithReviews(savedEntity);
    }

    @Override
    public List<PullRequest> saveAll(List<PullRequest> pullRequests) {
        return pullRequests.stream().map(this::save).toList();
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
    public List<PullRequest> findByDevelopmentAnalysisIdAndExternalIdIn(UUID analysisId, Collection<String> externalIds) {
        if (CollectionUtils.isEmpty(externalIds)) {
            return Collections.emptyList();
        }
        List<PullRequestJpaEntity> entities = pullRequestJpaRepository
                .findByDevelopmentAnalysisIdAndExternalIdIn(analysisId, externalIds);
        List<UUID> prIds = entities.stream().map(PullRequestJpaEntity::getId).toList();
        Map<UUID, List<PullRequestReviewJpaEntity>> reviewsByPrId = batchLoadReviews(prIds);
        return entities.stream()
                .map(entity -> mapToDomainWithReviews(entity,
                        reviewsByPrId.getOrDefault(entity.getId(), Collections.emptyList())))
                .toList();
    }

    @Override
    public PortPage<PullRequest> find(PullRequestFilterCriteria criteria, PortPageable portPageable) {
        JpaSpecification<PullRequestJpaEntity> spec = PullRequestSpecificationFactory.toSpecification(criteria);
        Pageable springPageable = toSpringPageable(portPageable);
        Page<PullRequestJpaEntity> entitiesPage = pullRequestJpaRepository.findAll(spec, springPageable);

        if (entitiesPage.isEmpty()) {
            return PortPage.<PullRequest>builder()
                    .content(Collections.emptyList())
                    .page(springPageable.getPageNumber())
                    .size(springPageable.getPageSize())
                    .totalElements(0)
                    .totalPages(0)
                    .hasNext(false)
                    .hasPrevious(false)
                    .build();
        }

        List<UUID> prIds = entitiesPage.getContent().stream()
                .map(PullRequestJpaEntity::getId)
                .toList();
        Map<UUID, List<PullRequestReviewJpaEntity>> reviewsByPrId = batchLoadReviews(prIds);

        List<PullRequest> content = entitiesPage.getContent().stream()
                .map(entity -> mapToDomainWithReviews(entity,
                        reviewsByPrId.getOrDefault(entity.getId(), Collections.emptyList())))
                .toList();
        return PortPage.from(new PageImpl<>(content, springPageable, entitiesPage.getTotalElements()));
    }

    @Override
    public List<PullRequest> findAll(PullRequestFilterCriteria criteria) {
        return find(criteria, PortPageable.unpaged()).getContent();
    }

    private static Pageable toSpringPageable(PortPageable portPageable) {
        if (portPageable == null) {
            return PageRequest.of(0, 20);
        }
        if (!portPageable.isSorted()) {
            return PageRequest.of(portPageable.getPage(), portPageable.getSize());
        }
        Sort.Direction direction = portPageable.getSortDirection() == SortDirection.DESC
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(portPageable.getPage(), portPageable.getSize(), Sort.by(direction, portPageable.getSortField()));
    }

    @Override
    public long count(PullRequestFilterCriteria criteria) {
        JpaSpecification<PullRequestJpaEntity> spec = PullRequestSpecificationFactory.toSpecification(criteria);
        return pullRequestJpaRepository.count(spec);
    }

    @Override
    public void deleteByDevelopmentAnalysisId(UUID analysisId) {
        reviewJpaRepository.deleteByDevelopmentAnalysisId(analysisId);
        pullRequestJpaRepository.deleteByDevelopmentAnalysisId(analysisId);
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
                .toList();
        prIds.forEach(reviewJpaRepository::deleteByPullRequestId);
        pullRequestJpaRepository.deleteAllById(prIds);
    }

    private PullRequest mapToDomainWithReviews(PullRequestJpaEntity entity) {
        List<PullRequestReviewJpaEntity> reviewEntities = reviewJpaRepository.findByPullRequestId(entity.getId());
        return mapToDomainWithReviews(entity, reviewEntities);
    }

    private PullRequest mapToDomainWithReviews(PullRequestJpaEntity entity,
            List<PullRequestReviewJpaEntity> reviewEntities) {
        PullRequest domain = mapper.toDomain(entity);
        List<PullRequestReview> reviews = reviewEntities.stream()
                .map(mapper::toDomain)
                .toList();
        domain.setReviews(reviews);
        return domain;
    }

    private Map<UUID, List<PullRequestReviewJpaEntity>> batchLoadReviews(List<UUID> prIds) {
        if (CollectionUtils.isEmpty(prIds)) {
            return Collections.emptyMap();
        }
        return reviewJpaRepository.findByPullRequestIdIn(prIds).stream()
                .collect(Collectors.groupingBy(PullRequestReviewJpaEntity::getPullRequestId));
    }
}
