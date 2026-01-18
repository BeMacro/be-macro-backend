package com.bemacro.integration.jira.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.jira.application.handler.BoardHandler;
import com.bemacro.integration.jira.application.handler.ConnectionHandler;
import com.bemacro.integration.jira.application.handler.IssueHandler;
import com.bemacro.integration.jira.application.handler.SprintHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Jira integration service.
 */
@Service("jira")
@RequiredArgsConstructor
@Slf4j
public class JiraService implements IntegrationAdapter {

    private final ConnectionHandler connectionHandler;
    private final BoardHandler boardHandler;
    private final SprintHandler sprintHandler;
    private final IssueHandler issueHandler;

    @Override
    @CircuitBreaker(name = "jira", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Jira connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }
    
    public List<BoardHandler.JiraBoard> listBoards(String url, String token) {
        return boardHandler.listBoards(url, token);
    }
    
    public List<SprintHandler.JiraSprint> listSprints(String url, String token, Long boardId) {
        return sprintHandler.listSprints(url, token, boardId);
    }
    
    public List<IssueHandler.JiraIssue> searchIssues(String url, String token, String jql) {
        return issueHandler.searchIssues(url, token, jql);
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("Jira circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Jira service is temporarily unavailable");
    }
}
