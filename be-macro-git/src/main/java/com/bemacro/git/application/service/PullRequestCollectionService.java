package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.PullRequestCollectionUseCase;
import com.bemacro.git.application.port.output.PullRequestFetcher;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.port.output.PullRequestSyncStateRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.entity.PullRequestSyncState;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.ReviewResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.bemacro.messaging.constant.MessagingConstants;
import com.bemacro.messaging.event.DatasourceHistoryEvent;
import com.bemacro.messaging.event.HistoryEventType;
import com.bemacro.messaging.event.HistoryStatus;
import com.bemacro.messaging.publisher.MessagePublisher;

/**
 * Collects and persists Pull Requests from SCM providers with incremental sync.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PullRequestCollectionService implements PullRequestCollectionUseCase {

    private final Map<String, PullRequestFetcher> fetchersByProvider;
    private final PullRequestRepository pullRequestRepository;
    private final PullRequestSyncStateRepository syncStateRepository;
    private final MessagePublisher messagePublisher;

    @Override
    @Transactional
    public CollectResult collectPullRequests(CollectCommand command) {
        log.info("Starting PR collection: datasource={}, provider={}",
                command.getDatasourceId(), command.getProvider());

        PullRequestSyncState syncState = syncStateRepository
                .findByDatasourceId(command.getDatasourceId())
                .orElse(PullRequestSyncState.builder()
                        .id(UUID.randomUUID())
                        .datasourceId(command.getDatasourceId())
                        .status(PullRequestSyncState.SyncStatus.IDLE)
                        .build());

        syncState.setStatus(PullRequestSyncState.SyncStatus.RUNNING);
        syncStateRepository.save(syncState);

        try {
            PullRequestFetcher fetcher = fetchersByProvider.get(command.getProvider());
            if (fetcher == null) {
                throw new IllegalArgumentException("Unknown provider: " + command.getProvider());
            }

            PullRequestFetcher.FetchRequest fetchRequest = new PullRequestFetcher.FetchRequest(
                    command.getRepositoryUrl(),
                    command.getOwner(),
                    command.getRepo(),
                    command.getProjectId(),
                    command.getOrganization(),
                    syncState.getLastSyncAt(),
                    Map.of("credentialsKey", command.getCredentialsKey()));

            long startTime = System.currentTimeMillis();
            String status = "SUCCESS";
            String message = "";
            List<PullRequestResponse> fetchedPRs = List.of();

            try {
                fetchedPRs = fetcher.fetchPullRequests(fetchRequest);
                message = "Fetched " + fetchedPRs.size() + " PRs from " + command.getProvider();
                log.info(message);
            } catch (Exception e) {
                status = "FAILURE";
                message = e.getMessage();
                throw e;
            } finally {
                DatasourceHistoryEvent event = DatasourceHistoryEvent.builder()
                        .datasourceId(command.getDatasourceId())
                        .eventType(HistoryEventType.PULL_REQUEST_SYNC)
                        .status("SUCCESS".equals(status) ? HistoryStatus.SUCCESS : HistoryStatus.FAILURE)
                        .message(message)
                        .endpoint("fetchPullRequests")
                        .durationMs(System.currentTimeMillis() - startTime)
                        .triggerUser("system")
                        .occurredAt(Instant.now())
                        .build();
                messagePublisher.publishAsync(MessagingConstants.ROUTING_KEY_DATASOURCE_HISTORY, event);
            }

            int newCount = 0;
            int updatedCount = 0;
            List<PullRequest> savedPRs = new ArrayList<>();
            Instant latestUpdatedAt = syncState.getLastPrUpdatedAt();

            for (PullRequestResponse response : fetchedPRs) {
                PullRequest pr = mapToEntity(response, command.getDatasourceId());

                var existing = pullRequestRepository
                        .findByDatasourceIdAndExternalId(command.getDatasourceId(), response.getExternalId());

                if (existing.isPresent()) {
                    pr.setId(existing.get().getId());
                    updatedCount++;
                } else {
                    pr.setId(UUID.randomUUID());
                    newCount++;
                }

                savedPRs.add(pullRequestRepository.save(pr));

                if (pr.getUpdatedAt() != null) {
                    if (latestUpdatedAt == null || pr.getUpdatedAt().isAfter(latestUpdatedAt)) {
                        latestUpdatedAt = pr.getUpdatedAt();
                    }
                }
            }

            syncState.setStatus(PullRequestSyncState.SyncStatus.IDLE);
            syncState.setLastSyncAt(Instant.now());
            syncState.setLastPrUpdatedAt(latestUpdatedAt);
            syncState.setLastSyncCount(fetchedPRs.size());
            syncState.setLastError(null);
            syncStateRepository.save(syncState);

            log.info("PR collection completed: new={}, updated={}", newCount, updatedCount);

            return CollectResult.builder()
                    .success(true)
                    .newPullRequests(newCount)
                    .updatedPullRequests(updatedCount)
                    .totalPullRequests(savedPRs.size())
                    .syncedAt(Instant.now())
                    .pullRequests(savedPRs)
                    .build();

        } catch (Exception e) {
            log.error("PR collection failed: datasource={}", command.getDatasourceId(), e);

            syncState.setStatus(PullRequestSyncState.SyncStatus.FAILED);
            syncState.setLastError(e.getMessage());
            syncStateRepository.save(syncState);

            return CollectResult.builder()
                    .success(false)
                    .errorMessage(e.getMessage())
                    .build();
        }
    }

    @Override
    @Transactional
    public CollectResult reanalyze(UUID datasourceId) {
        log.info("Starting full re-analyze: datasource={}", datasourceId);

        syncStateRepository.findByDatasourceId(datasourceId)
                .ifPresent(state -> {
                    state.setLastSyncAt(null);
                    state.setLastPrUpdatedAt(null);
                    state.setSyncCursor(null);
                    syncStateRepository.save(state);
                });

        pullRequestRepository.deleteByDatasourceId(datasourceId);

        return CollectResult.builder()
                .success(true)
                .newPullRequests(0)
                .updatedPullRequests(0)
                .totalPullRequests(0)
                .build();
    }

    private PullRequest mapToEntity(PullRequestResponse response, UUID datasourceId) {
        PullRequest pr = PullRequest.builder()
                .datasourceId(datasourceId)
                .externalId(response.getExternalId())
                .number(response.getNumber())
                .title(response.getTitle())
                .description(response.getDescription())
                .author(new Contributor(
                        response.getAuthorUsername(),
                        response.getAuthorEmail() != null ? response.getAuthorEmail() : ""))
                .sourceBranch(response.getSourceBranch())
                .targetBranch(response.getTargetBranch())
                .sourceRepoFullName(response.getSourceRepoFullName())
                .targetRepoFullName(response.getTargetRepoFullName())
                .state(response.getState())
                .draft(response.isDraft())
                .revert(response.isRevert())
                .revertedRef(response.getRevertedRef())
                .createdAt(response.getCreatedAt())
                .updatedAt(response.getUpdatedAt())
                .mergedAt(response.getMergedAt())
                .closedAt(response.getClosedAt())
                .mergedBy(response.getMergedBy())
                .mergeCommitSha(response.getMergeCommitSha())
                .webUrl(response.getWebUrl())
                .provider(response.getProvider())
                .commitShas(response.getCommitShas())
                .build();

        if (response.getReviews() != null) {
            List<PullRequestReview> reviews = response.getReviews().stream()
                    .map(this::mapReview)
                    .toList();
            pr.setReviews(reviews);
        }

        return pr;
    }

    private PullRequestReview mapReview(ReviewResponse response) {
        return PullRequestReview.builder()
                .id(UUID.randomUUID())
                .externalId(response.getExternalId())
                .reviewer(new Contributor(
                        response.getReviewerUsername(),
                        response.getReviewerEmail() != null ? response.getReviewerEmail() : ""))
                .state(response.getState())
                .body(response.getBody())
                .submittedAt(response.getSubmittedAt())
                .build();
    }

}
