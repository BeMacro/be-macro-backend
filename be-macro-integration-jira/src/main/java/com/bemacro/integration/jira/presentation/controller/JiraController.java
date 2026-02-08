package com.bemacro.integration.jira.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.jira.application.handler.BoardHandler;
import com.bemacro.integration.jira.application.handler.IssueHandler;
import com.bemacro.integration.jira.application.handler.SprintHandler;
import com.bemacro.integration.jira.application.service.JiraService;
import com.bemacro.integration.core.model.specification.Board;
import com.bemacro.integration.core.model.specification.Project;
import com.bemacro.integration.jira.application.handler.ProjectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for Jira integration endpoints.
 * All endpoints use datasource ID; token is resolved internally (token does not flow in the system).
 */
@RestController
@RequestMapping("/api/v1/integrations/jira")
@RequiredArgsConstructor
public class JiraController {

    private final JiraService jiraService;
    private final DatasourceService datasourceService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return jiraService.testConnection(request);
    }

    @GetMapping("/datasources/{datasourceId}/boards")
    public ApiResponse<List<Board>> listBoards(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        String url = getUrl(datasourceId);
        String token = datasourceService.getToken(datasourceId);
        return ApiResponse.success(jiraService.listBoards(url, token, query));
    }

    @GetMapping("/datasources/{datasourceId}/projects")
    public ApiResponse<List<Project>> listProjects(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) String query) {
        String url = getUrl(datasourceId);
        String token = datasourceService.getToken(datasourceId);
        return ApiResponse.success(jiraService.listProjects(url, token, query));
    }

    @GetMapping("/datasources/{datasourceId}/boards/{boardId}/sprints")
    public ApiResponse<List<SprintHandler.JiraSprint>> listSprints(
            @PathVariable UUID datasourceId,
            @PathVariable Long boardId) {
        String url = getUrl(datasourceId);
        String token = datasourceService.getToken(datasourceId);
        return ApiResponse.success(jiraService.listSprints(url, token, boardId));
    }

    @GetMapping("/datasources/{datasourceId}/search")
    public ApiResponse<List<IssueHandler.JiraIssue>> searchIssues(
            @PathVariable UUID datasourceId,
            @RequestParam String jql) {
        String url = getUrl(datasourceId);
        String token = datasourceService.getToken(datasourceId);
        return ApiResponse.success(jiraService.searchIssues(url, token, jql));
    }

    private String getUrl(UUID datasourceId) {
        Datasource ds = datasourceService.getDatasourceEntity(datasourceId);
        if (ds.getUrl() == null || ds.getUrl().getValue() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Datasource URL is not set");
        }
        return ds.getUrl().getValue();
    }
}
