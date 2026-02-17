package com.bemacro.git.application.service;

import com.bemacro.git.application.port.input.PullRequestCollectionUseCase;
import com.bemacro.git.application.port.output.*;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestCommit;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.valueobject.Contributor;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.ReviewState;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.messaging.event.HistoryEventType;
import com.bemacro.messaging.event.HistoryStatus;
import com.bemacro.messaging.event.DatasourceHistoryEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/**
 * Service for collecting pull requests from SCM platforms.
 * Uses port/adapter pattern to avoid circular dependencies.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PullRequestCollectionService implements PullRequestCollectionUseCase {

        private final DatasourcePort datasourcePort;
        private final ScmIntegrationPort scmIntegrationPort;
        private final PullRequestRepository pullRequestRepository;
        private final ApplicationEventPublisher eventPublisher;
        private final PullRequestCommitRepository pullRequestCommitRepository;
        private final CommitRepository commitRepository;
        private final PrBottleneckAggregationService prBottleneckAggregationService;
        private final PrFlagDetectionService prFlagDetectionService;
        private final DevelopmentAnalysisSettingsService developmentAnalysisSettingsService;

        @Override
        @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
        public CollectResult collectPullRequests(CollectCommand command) {
                log.info("Collecting pull requests for datasource: {}, repo: {}/{}",
                                command.getDatasourceId(), command.getOwner(), command.getRepo());

                Instant startTime = Instant.now();

                try {
                        // Get platform type and token through port
                        var scmType = datasourcePort.getScmType(command.getDatasourceId());
                        String token = command.getCredentialsKey() != null ? command.getCredentialsKey()
                                        : datasourcePort.getToken(command.getDatasourceId());

                        String owner = command.getOwner();
                        String repo = command.getRepo();

                        // Fetch PRs through SCM integration port
                        List<PullRequestResponse> prResponses = scmIntegrationPort.fetchPullRequests(
                                        token, scmType.name(), owner, repo, "all");

                        // Convert and save to database
                        int newCount = 0;
                        int updatedCount = 0;
                        List<PullRequest> savedPrs = new ArrayList<>();

                        UUID analysisId = command.getDevelopmentAnalysisId() != null
                                        ? command.getDevelopmentAnalysisId()
                                        : command.getDatasourceId();

                        // Get effective settings once for all PRs
                        var effectiveSettings = developmentAnalysisSettingsService.getSettings(analysisId);

                        for (PullRequestResponse pr : prResponses) {
                                var existingOpt = pullRequestRepository.findByDevelopmentAnalysisIdAndExternalId(
                                                analysisId, pr.externalId());

                                PullRequest pullRequest;
                                boolean isNew = false;
                                if (existingOpt.isPresent()) {
                                        pullRequest = existingOpt.get();
                                        updateFromResponse(pullRequest, pr);
                                        updatedCount++;
                                } else {
                                        pullRequest = createFromResponse(pr, analysisId,
                                                        owner + "/" + repo, scmType.name());
                                        newCount++;
                                        isNew = true;
                                }

                                // Save PR first
                                PullRequest savedPr = pullRequestRepository.save(pullRequest);

                                // Save PR-Commit relationships (only for new PRs or if commits changed)
                                if (isNew || pr.commitShas() != null) {
                                        savePrCommitRelationships(savedPr, pr.commitShas());
                                }

                                // Set PR-level flags (quick fix, conflict from integration)
                                prFlagDetectionService.detectPrFlags(
                                        savedPr,
                                        pr.hasConflicts(),
                                        effectiveSettings
                                );

                                // Calculate bottlenecks from commits
                                // Only if we have commits in the database
                                if (CollectionUtils.isNotEmpty(pr.commitShas())) {
                                        try {
                                                prBottleneckAggregationService.calculatePrBottlenecks(
                                                        savedPr.getId(),
                                                        effectiveSettings
                                                );
                                        } catch (Exception e) {
                                                log.warn("Failed to calculate bottlenecks for PR {}: {}",
                                                        savedPr.getId(), e.getMessage());
                                        }
                                }

                                // Save again with flags and bottlenecks
                                savedPrs.add(pullRequestRepository.save(savedPr));
                        }

                        log.info("Collected {} PRs ({} new, {} updated) for {}/{}",
                                        savedPrs.size(), newCount, updatedCount, owner, repo);

                        // Publish success event
                        publishHistoryEvent(command.getDatasourceId(), HistoryEventType.PR_SYNC,
                                        HistoryStatus.SUCCESS,
                                        String.format("Collected %d PRs (%d new, %d updated) from %s/%s",
                                                        savedPrs.size(), newCount, updatedCount, owner, repo),
                                        startTime);

                        return CollectResult.builder()
                                        .success(true)
                                        .newPullRequests(newCount)
                                        .updatedPullRequests(updatedCount)
                                        .totalPullRequests(savedPrs.size())
                                        .syncedAt(Instant.now())
                                        .pullRequests(savedPrs)
                                        .build();

                } catch (Exception e) {
                        log.error("Failed to collect pull requests for datasource: {}", command.getDatasourceId(), e);

                        // Publish failure event
                        publishHistoryEvent(command.getDatasourceId(), HistoryEventType.PR_SYNC,
                                        HistoryStatus.FAILURE,
                                        "Failed to collect PRs: " + e.getMessage(),
                                        startTime);

                        return CollectResult.builder()
                                        .success(false)
                                        .errorMessage(e.getMessage())
                                        .syncedAt(Instant.now())
                                        .build();
                }
        }

        @Override
        @Transactional
        public CollectResult reanalyze(UUID datasourceId) {
                log.info("Reanalyzing pull requests for datasource: {}", datasourceId);
                // Re-fetch and update all PRs - placeholder implementation
                return CollectResult.builder()
                                .success(true)
                                .syncedAt(Instant.now())
                                .build();
        }

        private PullRequest createFromResponse(PullRequestResponse pr, UUID developmentAnalysisId,
                        String repositoryFullName, String platform) {
                return PullRequest.builder()
                                .id(UUID.randomUUID())
                                .developmentAnalysisId(developmentAnalysisId)
                                .externalId(pr.externalId())
                                .number(pr.number())
                                .title(pr.title())
                                .description(pr.description())
                                .author(new Contributor(
                                                pr.authorName() != null ? pr.authorName() : "unknown",
                                                pr.authorEmail() != null ? pr.authorEmail() : "unknown@email.com"))
                                .sourceBranch(pr.sourceBranch())
                                .targetBranch(pr.targetBranch())
                                .sourceRepoFullName(repositoryFullName)
                                .targetRepoFullName(repositoryFullName)
                                .state(pr.state() != null ? pr.state() : PullRequestState.OPEN)
                                .draft(pr.isDraft() != null && pr.isDraft())
                                .createdAt(pr.createdAt())
                                .updatedAt(pr.updatedAt())
                                .mergedAt(pr.mergedAt())
                                .closedAt(pr.closedAt())
                                .mergedBy(pr.mergedBy())
                                .mergeCommitSha(pr.mergeCommitSha())
                                .webUrl(pr.webUrl())
                                .provider(platform)
                                .commitShas(pr.commitShas() != null ? new HashSet<>(pr.commitShas()) : new HashSet<>())
                                .reviews(toReviews(pr.reviews()))
                                .build();
        }

        private void updateFromResponse(PullRequest pr, PullRequestResponse response) {
                pr.setTitle(response.title());
                pr.setDescription(response.description());
                pr.setState(response.state() != null ? response.state() : pr.getState());
                pr.setDraft(response.isDraft() != null && response.isDraft());
                pr.setUpdatedAt(response.updatedAt());
                pr.setMergedAt(response.mergedAt());
                pr.setClosedAt(response.closedAt());
                pr.setMergedBy(response.mergedBy());
                pr.setMergeCommitSha(response.mergeCommitSha());
                if (response.commitShas() != null) {
                        pr.setCommitShas(new HashSet<>(response.commitShas()));
                }
                if (response.reviews() != null) {
                        pr.setReviews(toReviews(response.reviews()));
                }
        }

        private List<PullRequestReview> toReviews(List<PullRequestResponse.ReviewResponse> from) {
                if (CollectionUtils.isEmpty(from)) return new ArrayList<>();
                List<PullRequestReview> list = new ArrayList<>();
                for (PullRequestResponse.ReviewResponse r : from) {
                        String name = r.reviewerName() != null ? r.reviewerName() : "unknown";
                        String email = StringUtils.isNotBlank(r.reviewerEmail())
                                ? r.reviewerEmail() : "unknown@email.com";
                        list.add(PullRequestReview.builder()
                                .id(UUID.randomUUID())
                                .pullRequestId(null)
                                .externalId(null)
                                .reviewer(new Contributor(name, email))
                                .state(r.state() != null ? r.state() : ReviewState.PENDING)
                                .body(r.body())
                                .submittedAt(r.submittedAt())
                                .build());
                }
                return list;
        }

        /**
         * Save PR-Commit relationships.
         * This creates the junction table entries linking PRs to commits with order.
         *
         * IMPORTANT: This is done once during PR sync and never recalculated.
         * We use the commit order from the PR response (which should be chronological).
         */
        private void savePrCommitRelationships(PullRequest pr, List<String> commitShas) {
                if (CollectionUtils.isEmpty(commitShas)) {
                        log.debug("No commits to save for PR {}", pr.getId());
                        return;
                }

                // Delete existing relationships (in case commits changed)
                pullRequestCommitRepository.deleteByPrId(pr.getId());

                // Create new relationships
                List<PullRequestCommit> relationships = new ArrayList<>();
                for (int i = 0; i < commitShas.size(); i++) {
                        String commitSha = commitShas.get(i);

                        // Only create relationship if commit exists in database
                        // (commits should be synced separately via JGit)
                        if (commitRepository.existsBySha(commitSha)) {
                                PullRequestCommit relationship = PullRequestCommit.builder()
                                        .prId(pr.getId())
                                        .commitSha(commitSha)
                                        .orderIndex(i)
                                        .createdAt(java.time.Instant.now())
                                        .updatedAt(java.time.Instant.now())
                                        .build();
                                relationships.add(relationship);
                        } else {
                                log.debug("Commit {} not found in database, skipping PR-Commit relationship", commitSha);
                        }
                }

                if (!relationships.isEmpty()) {
                        pullRequestCommitRepository.saveAll(relationships);
                        log.debug("Saved {} PR-Commit relationships for PR {}", relationships.size(), pr.getId());
                }
        }

        private void publishHistoryEvent(UUID datasourceId, HistoryEventType eventType,
                        HistoryStatus status, String message, Instant startTime) {
                long durationMs = Duration.between(startTime, Instant.now()).toMillis();

                DatasourceHistoryEvent event = DatasourceHistoryEvent.builder()
                                .datasourceId(datasourceId)
                                .eventType(eventType)
                                .status(status)
                                .message(message)
                                .durationMs(durationMs)
                                .occurredAt(Instant.now())
                                .build();

                eventPublisher.publishEvent(event);
        }
}
