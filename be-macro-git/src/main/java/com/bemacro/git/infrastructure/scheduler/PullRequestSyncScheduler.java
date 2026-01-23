package com.bemacro.git.infrastructure.scheduler;

import com.bemacro.git.application.port.input.PullRequestCollectionUseCase;
import com.bemacro.git.application.port.output.DatasourceInfo;
import com.bemacro.git.application.port.output.DatasourceProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job for periodic PR sync.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PullRequestSyncScheduler {

    private final PullRequestCollectionUseCase pullRequestCollectionUseCase;
    private final DatasourceProvider datasourceProvider;

    @Scheduled(fixedRateString = "${bemacro.pr.sync.interval:900000}")
    public void syncPullRequests() {
        log.info("Starting scheduled PR sync");

        var datasources = datasourceProvider.getActiveDatasources();
        log.info("Found {} active datasources", datasources.size());

        for (var ds : datasources) {
            try {
                // Skip datasources without valid owner/repo info
                // These are handled by DevelopmentAnalysis sync instead
                if (ds.owner() == null || ds.repo() == null) {
                    log.debug("Skipping datasource {} - no owner/repo configured (handled by analysis sync)", ds.id());
                    continue;
                }

                var command = PullRequestCollectionUseCase.CollectCommand.builder()
                        .datasourceId(ds.id())
                        .provider(ds.provider())
                        .repositoryUrl(ds.repositoryUrl())
                        .owner(ds.owner())
                        .repo(ds.repo())
                        .projectId(ds.projectId())
                        .organization(ds.organization())
                        .credentialsKey(ds.credentialsKey())
                        .build();

                var result = pullRequestCollectionUseCase.collectPullRequests(command);

                if (result.isSuccess()) {
                    log.info("Synced {}: {} new, {} updated PRs",
                            ds.id(), result.getNewPullRequests(), result.getUpdatedPullRequests());
                } else {
                    log.warn("Failed to sync {}: {}", ds.id(), result.getErrorMessage());
                }

            } catch (Exception e) {
                log.warn("Failed to sync {}: {}", ds.id(), e.getMessage());
            }
        }

        log.info("Scheduled PR sync completed");
    }
}
