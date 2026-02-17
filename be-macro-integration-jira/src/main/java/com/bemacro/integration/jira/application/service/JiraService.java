package com.bemacro.integration.jira.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.application.port.output.IntegrationSpecificationPort;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.BoardStatus;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.WorkItem;
import com.bemacro.integration.jira.application.handler.BoardHandler;
import com.bemacro.integration.jira.application.handler.ConnectionHandler;
import com.bemacro.integration.jira.application.handler.IssueHandler;
import com.bemacro.integration.jira.application.handler.ProjectHandler;
import com.bemacro.integration.jira.application.handler.SprintHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Jira integration service (specification/board-centric).
 * Returns canonical types (Project, Board, BoardConfig, WorkItem) regardless of Jira API shape.
 */
@Service("jira")
@RequiredArgsConstructor
@Slf4j
public class JiraService implements IntegrationSpecificationPort {

    private final ConnectionHandler connectionHandler;
    private final BoardHandler boardHandler;
    private final SprintHandler sprintHandler;
    private final IssueHandler issueHandler;
    private final ProjectHandler projectHandler;

    @Override
    @CircuitBreaker(name = "jira", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Jira connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    @Override
    public List<Board> listBoards(String url, String token, String query) {
        return boardHandler.listBoards(url, token, query).stream()
                .map(b -> Board.builder()
                        .id(String.valueOf(b.id()))
                        .name(b.name())
                        .type(b.type())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<Project> listProjects(String url, String token, String query) {
        return projectHandler.listProjects(url, token, query).stream()
                .map(p -> Project.builder()
                        .id(p.id())
                        .key(p.key())
                        .name(p.name())
                        .type(p.type())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public BoardConfig getBoardConfiguration(String url, String token, String boardId) {
        BoardHandler.JiraBoardConfig config = boardHandler.getBoardConfiguration(url, token, Long.valueOf(boardId));
        List<BoardStatus> statuses = config.statuses().stream()
                .map(id -> BoardStatus.builder().id(id).name(id).build())
                .collect(Collectors.toList());
        return BoardConfig.builder()
                .boardId(String.valueOf(config.boardId()))
                .statuses(statuses)
                .issueTypes(Collections.emptyList())
                .priorities(Collections.emptyList())
                .build();
    }

    @Override
    public List<WorkItem> fetchWorkItems(String url, String token, String projectKey, String boardId, Instant since) {
        return issueHandler.fetchRawIssues(url, token, projectKey, since).stream()
                .map(p -> WorkItem.builder()
                        .id(p.getExternalId())
                        .key(p.getExternalKey())
                        .projectKey(projectKey)
                        .updatedAt(p.getUpdatedAt())
                        .rawJsonPayload(p.getRawJsonPayload())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<Sprint> listSprints(String url, String token, String boardId, String query) {
        return sprintHandler.listSprints(url, token, Long.valueOf(boardId)).stream()
                .map(s -> Sprint.builder()
                        .id(String.valueOf(s.id()))
                        .name(s.name())
                        .state(s.state())
                        .startDate(s.startDate() != null ? Instant.parse(s.startDate()) : null)
                        .endDate(s.endDate() != null ? Instant.parse(s.endDate()) : null)
                        .boardId(boardId)
                        .build())
                .collect(Collectors.toList());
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
