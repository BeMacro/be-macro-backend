package com.bemacro.integration.azure.specification.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.azure.specification.application.handler.BoardHandler;
import com.bemacro.integration.azure.specification.application.handler.ConnectionHandler;
import com.bemacro.integration.azure.specification.application.handler.SprintHandler;
import com.bemacro.integration.azure.specification.application.handler.WorkItemHandler;
import com.bemacro.integration.azure.specification.domain.AzureBoardDTO;
import com.bemacro.integration.azure.specification.domain.AzureIterationDTO;
import com.bemacro.integration.azure.specification.domain.AzureWorkItemDTO;
import com.bemacro.integration.core.adapter.IntegrationSpecificationAdapter;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.model.specification.Board;
import com.bemacro.integration.core.model.specification.BoardConfig;
import com.bemacro.integration.core.model.specification.Project;
import com.bemacro.integration.core.model.specification.WorkItem;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Azure DevOps Specification integration: boards, work items, iterations.
 * Returns canonical types (Project, Board, BoardConfig, WorkItem) regardless of Azure API shape.
 */
@Service("azure_devops")
@RequiredArgsConstructor
@Slf4j
public class AzureDevOpsSpecificationService implements IntegrationSpecificationAdapter {

    private final ConnectionHandler connectionHandler;
    private final BoardHandler boardHandler;
    private final WorkItemHandler workItemHandler;
    private final SprintHandler sprintHandler;

    @Override
    @CircuitBreaker(name = "azureSpecification", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        return connectionHandler.testConnection(request);
    }

    @Override
    public List<Project> listProjects(String url, String token, String query) {
        return new ArrayList<>();
    }

    @Override
    public List<Board> listBoards(String url, String token, String query) {
        return new ArrayList<>();
    }

    @Override
    public BoardConfig getBoardConfiguration(String url, String token, String boardId) {
        return null;
    }

    @Override
    public List<WorkItem> fetchWorkItems(String url, String token, String projectKey, String boardId, Instant since) {
        return new ArrayList<>();
    }

    public List<AzureBoardDTO> listBoardsForProject(String token, String organization, String project) {
        return boardHandler.listBoards(token, organization, project);
    }

    public AzureBoardDTO getBoard(String token, String organization, String project, String boardId) {
        return boardHandler.getBoard(token, organization, project, boardId);
    }

    public List<AzureWorkItemDTO> queryWorkItems(String token, String organization, String project, String query) {
        return workItemHandler.queryWorkItems(token, organization, project, query);
    }

    public List<AzureIterationDTO> listIterations(String token, String organization, String project) {
        return sprintHandler.listIterations(token, organization, project);
    }

    public List<AzureWorkItemDTO> getIterationWorkItems(String token, String organization, String project, String iterationId) {
        return sprintHandler.getIterationWorkItems(token, organization, project, iterationId);
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("Azure DevOps Specification circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Azure DevOps Boards service is temporarily unavailable");
    }
}
