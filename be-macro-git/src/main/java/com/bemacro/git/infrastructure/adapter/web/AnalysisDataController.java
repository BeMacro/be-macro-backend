package com.bemacro.git.infrastructure.adapter.web;

import com.bemacro.git.application.service.AnalysisDataService;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.PullRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller for accessing raw data of an analysis.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/development-analyses")
@RequiredArgsConstructor
public class AnalysisDataController {

    private final AnalysisDataService analysisDataService;

    /**
     * Gets all commits for an analysis.
     */
    @GetMapping("/{id}/commits")
    public ResponseEntity<List<Commit>> getCommits(@PathVariable UUID id) {
        log.debug("Getting commits for analysis: {}", id);
        return ResponseEntity.ok(analysisDataService.getCommits(id));
    }

    /**
     * Gets all pull requests for an analysis.
     */
    @GetMapping("/{id}/pull-requests")
    public ResponseEntity<List<PullRequest>> getPullRequests(@PathVariable UUID id) {
        log.debug("Getting pull requests for analysis: {}", id);
        return ResponseEntity.ok(analysisDataService.getPullRequests(id));
    }
}
