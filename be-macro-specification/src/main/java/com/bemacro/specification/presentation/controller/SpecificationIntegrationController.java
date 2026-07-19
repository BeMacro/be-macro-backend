package com.bemacro.specification.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.specification.application.service.SpecificationDiscoveryService;
import com.bemacro.specification.presentation.dto.board.Board;
import com.bemacro.specification.presentation.dto.board.BoardConfig;
import com.bemacro.specification.presentation.dto.board.Project;
import com.bemacro.specification.presentation.dto.board.Sprint;
import com.bemacro.specification.presentation.dto.board.Team;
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

    private final SpecificationDiscoveryService discoveryService;

    @GetMapping("/datasources/{datasourceId}/projects")
    @RequirePermission("specification.view")
    public ApiResponse<List<Project>> listProjects(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(discoveryService.listProjects(datasourceId, query));
    }

    @GetMapping("/datasources/{datasourceId}/boards")
    @RequirePermission("specification.view")
    public ApiResponse<List<Board>> listBoards(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(discoveryService.listBoards(datasourceId, query));
    }

    @GetMapping("/datasources/{datasourceId}/boards/{boardId}/configuration")
    @RequirePermission("specification.view")
    public ApiResponse<BoardConfig> getBoardConfiguration(
            @PathVariable UUID datasourceId,
            @PathVariable String boardId) {
        return ApiResponse.success(discoveryService.getBoardConfiguration(datasourceId, boardId));
    }

    @GetMapping("/datasources/{datasourceId}/boards/{boardId}/sprints")
    @RequirePermission("specification.view")
    public ApiResponse<List<Sprint>> listSprints(
            @PathVariable UUID datasourceId,
            @PathVariable String boardId,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(discoveryService.listSprints(datasourceId, boardId, query));
    }

    @GetMapping("/datasources/{datasourceId}/projects/{projectKey}/teams")
    @RequirePermission("specification.view")
    public ApiResponse<List<Team>> listTeams(
            @PathVariable UUID datasourceId,
            @PathVariable String projectKey,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(discoveryService.listTeams(datasourceId, projectKey, query));
    }

    @GetMapping("/datasources/{datasourceId}/projects/{projectKey}/area-paths")
    @RequirePermission("specification.view")
    public ApiResponse<List<String>> listAreaPaths(
            @PathVariable UUID datasourceId,
            @PathVariable String projectKey) {
        return ApiResponse.success(discoveryService.listAreaPaths(datasourceId, projectKey));
    }
}