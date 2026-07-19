package com.bemacro.git.presentation.controller;

import com.bemacro.git.application.service.AnalysisDataService;
import com.bemacro.git.presentation.dto.CommitDto;
import com.bemacro.git.presentation.dto.PullRequestDto;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    @RequirePermission("git.view")
    public ApiResponse<List<CommitDto>> getCommits(@PathVariable UUID id) {
        log.debug("Getting commits for analysis: {}", id);
        List<CommitDto> dtos = analysisDataService.getCommits(id).stream()
                .map(c -> new CommitDto(
                        c.getId() != null ? c.getId().value() : null,
                        c.getAuthor() != null ? c.getAuthor().name() : null,
                        c.getMessage(),
                        c.getAuthorDate()))
                .toList();
        return ApiResponse.success(dtos);
    }

    /**
     * Gets all pull requests for an analysis.
     */
    @GetMapping("/{id}/pull-requests")
    @RequirePermission("git.view")
    public ApiResponse<List<PullRequestDto>> getPullRequests(@PathVariable UUID id) {
        log.debug("Getting pull requests for analysis: {}", id);
        List<PullRequestDto> dtos = analysisDataService.getPullRequests(id).stream()
                .map(pr -> new PullRequestDto(
                        pr.getId() != null ? pr.getId().toString() : null,
                        pr.getTitle(),
                        pr.getAuthor() != null ? pr.getAuthor().name() : null,
                        pr.getState() != null ? pr.getState().name() : null))
                .toList();
        return ApiResponse.success(dtos);
    }
}
