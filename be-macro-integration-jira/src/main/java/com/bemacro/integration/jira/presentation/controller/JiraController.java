package com.bemacro.integration.jira.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.jira.application.handler.BoardHandler;
import com.bemacro.integration.jira.application.handler.IssueHandler;
import com.bemacro.integration.jira.application.handler.SprintHandler;
import com.bemacro.integration.jira.application.service.JiraService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for Jira integration endpoints.
 */
@RestController
@RequestMapping("/api/v1/integrations/jira")
@RequiredArgsConstructor
public class JiraController {

    private final JiraService jiraService;

    @PostMapping("/test-connection")
    public TestConnectionResponse testConnection(@RequestBody TestConnectionRequest request) {
        return jiraService.testConnection(request);
    }
    
    @GetMapping("/boards")
    public ApiResponse<List<BoardHandler.JiraBoard>> listBoards(
            @RequestHeader("X-Integration-Url") String url,
            @RequestHeader("Authorization") String token) {
        return ApiResponse.success(jiraService.listBoards(url, token));
    }
    
    @GetMapping("/boards/{boardId}/sprints")
    public ApiResponse<List<SprintHandler.JiraSprint>> listSprints(
            @PathVariable Long boardId,
            @RequestHeader("X-Integration-Url") String url,
            @RequestHeader("Authorization") String token) {
        return ApiResponse.success(jiraService.listSprints(url, token, boardId));
    }
    
    @GetMapping("/search")
    public ApiResponse<List<IssueHandler.JiraIssue>> searchIssues(
            @RequestParam String jql,
            @RequestHeader("X-Integration-Url") String url,
            @RequestHeader("Authorization") String token) {
        return ApiResponse.success(jiraService.searchIssues(url, token, jql));
    }
}
