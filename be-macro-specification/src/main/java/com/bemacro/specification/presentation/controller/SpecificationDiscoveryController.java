package com.bemacro.specification.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.Team;
import com.bemacro.specification.application.service.SpecificationDiscoveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller for specification/board discovery (wizard: projects, boards, board config).
 * Belongs to specification module only. Source code discovery (repos, commits, PRs)
 * is under server/git and uses ScmIntegrationPort / integration DTOs.
 */
@RestController
@RequestMapping("/api/v1/specification-discovery")
@RequiredArgsConstructor
public class SpecificationDiscoveryController {

    private final SpecificationDiscoveryService discoveryService;

    @GetMapping("/{datasourceId}/projects")
    public ApiResponse<List<Project>> listProjects(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(discoveryService.listProjects(datasourceId, query));
    }

    @GetMapping("/{datasourceId}/boards")
    public ApiResponse<List<Board>> listBoards(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(discoveryService.listBoards(datasourceId, query));
    }

    @GetMapping("/{datasourceId}/boards/{boardId}/configuration")
    public ApiResponse<BoardConfig> getBoardConfiguration(
            @PathVariable UUID datasourceId,
            @PathVariable String boardId) {
        return ApiResponse.success(discoveryService.getBoardConfiguration(datasourceId, boardId));
    }

    @GetMapping("/{datasourceId}/boards/{boardId}/sprints")
    public ApiResponse<List<Sprint>> listSprints(
            @PathVariable UUID datasourceId,
            @PathVariable String boardId,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(discoveryService.listSprints(datasourceId, boardId, query));
    }

    // ═══════════════════════════════════════════════════════════════
    // AZURE DEVOPS SPECIFIC
    // ═══════════════════════════════════════════════════════════════

    @GetMapping("/{datasourceId}/projects/{projectKey}/teams")
    public ApiResponse<List<Team>> listTeams(
            @PathVariable UUID datasourceId,
            @PathVariable String projectKey,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(discoveryService.listTeams(datasourceId, projectKey, query));
    }

    @GetMapping("/{datasourceId}/projects/{projectKey}/areas")
    public ApiResponse<List<String>> listAreaPaths(
            @PathVariable UUID datasourceId,
            @PathVariable String projectKey) {
        return ApiResponse.success(discoveryService.listAreaPaths(datasourceId, projectKey));
    }
}
