package com.bemacro.git.infrastructure.adapter.datasource;

import com.bemacro.common.port.GitAnalysisPort;
import com.bemacro.git.application.port.input.CommitCollectionUseCase;
import com.bemacro.git.application.port.input.CommitCollectionUseCase.CollectCommitsCommand;
import com.bemacro.git.domain.entity.Commit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Adapter implementing GitAnalysisPort from datasource module.
 * Bridges datasource requests to git module's commit collection.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GitAnalysisAdapter implements GitAnalysisPort {

    private final CommitCollectionUseCase commitCollectionUseCase;

    @Override
    public GitAnalysisResult collectCommits(GitAnalysisRequest request) {
        log.info("Starting git analysis for datasource: {}", request.datasourceId());
        long startTime = Instant.now().toEpochMilli();

        try {
            CollectCommitsCommand command = new CollectCommitsCommand(
                    request.datasourceId(),
                    request.repositoryUrl(),
                    request.authToken(),
                    request.startDate(),
                    request.endDate()
            );

            List<Commit> commits = commitCollectionUseCase.collectCommits(command);

            int totalFiles = commits.stream()
                    .mapToInt(c -> c.getFileChanges().size())
                    .sum();

            long duration = Instant.now().toEpochMilli() - startTime;
            
            log.info("Git analysis completed: datasource={}, commits={}, files={}, duration={}ms",
                    request.datasourceId(), commits.size(), totalFiles, duration);

            return GitAnalysisResult.success(
                    request.datasourceId(),
                    commits.size(),
                    totalFiles,
                    duration
            );

        } catch (Exception e) {
            long duration = Instant.now().toEpochMilli() - startTime;
            log.error("Git analysis failed for datasource: {}", request.datasourceId(), e);
            return GitAnalysisResult.failure(request.datasourceId(), duration, e.getMessage());
        }
    }
}
