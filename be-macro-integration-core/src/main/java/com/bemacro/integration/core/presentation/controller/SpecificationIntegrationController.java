package com.bemacro.integration.core.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.integration.core.application.service.SpecificationIntegrationQueryService;
import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.Team;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Generic Specification integration endpoints.
 * Works with any Specification platform (Jira, Azure Boards) through the adapter pattern.
 */
@RestController
@RequestMapping("/api/v1/specification")
@RequiredArgsConstructor
public class SpecificationIntegrationController {

    private final SpecificationIntegrationQueryService specificationQueryService;

    @GetMapping("/datasources/{datasourceId}/projects")
    public ApiResponse<List<Project>> listProjects(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(specificationQueryService.listProjects(datasourceId, query));
    }

    @GetMapping("/datasources/{datasourceId}/boards")
    public ApiResponse<List<Board>> listBoards(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(specificationQueryService.listBoards(datasourceId, query));
    }

    @GetMapping("/datasources/{datasourceId}/boards/{boardId}/configuration")
    public ApiResponse<BoardConfig> getBoardConfiguration(
            @PathVariable UUID datasourceId,
            @PathVariable String boardId) {
        return ApiResponse.success(specificationQueryService.getBoardConfiguration(datasourceId, boardId));
    }

    @GetMapping("/datasources/{datasourceId}/boards/{boardId}/sprints")
    public ApiResponse<List<Sprint>> listSprints(
            @PathVariable UUID datasourceId,
            @PathVariable String boardId,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(specificationQueryService.listSprints(datasourceId, boardId, query));
    }

    @GetMapping("/datasources/{datasourceId}/projects/{projectKey}/teams")
    public ApiResponse<List<Team>> listTeams(
            @PathVariable UUID datasourceId,
            @PathVariable String projectKey,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(specificationQueryService.listTeams(datasourceId, projectKey, query));
    }

    @GetMapping("/datasources/{datasourceId}/projects/{projectKey}/area-paths")
    public ApiResponse<List<String>> listAreaPaths(
            @PathVariable UUID datasourceId,
            @PathVariable String projectKey) {
        return ApiResponse.success(specificationQueryService.listAreaPaths(datasourceId, projectKey));
    }
}
