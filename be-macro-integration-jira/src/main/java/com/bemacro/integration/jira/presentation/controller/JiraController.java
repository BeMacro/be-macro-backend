package com.bemacro.integration.jira.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.jira.application.handler.IssueHandler;
import com.bemacro.integration.jira.application.service.JiraService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Jira-specific endpoints.
 * Generic specification operations use /api/v1/specification/*.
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
