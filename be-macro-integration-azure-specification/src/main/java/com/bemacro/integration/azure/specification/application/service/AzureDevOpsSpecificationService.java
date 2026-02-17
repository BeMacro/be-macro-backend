package com.bemacro.integration.azure.specification.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.azure.specification.application.handler.BoardHandler;
import com.bemacro.integration.azure.specification.application.handler.ConnectionHandler;
import com.bemacro.integration.azure.specification.application.handler.SprintHandler;
import com.bemacro.integration.azure.specification.application.handler.TeamHandler;
import com.bemacro.integration.azure.specification.application.handler.WorkItemHandler;
import com.bemacro.integration.azure.specification.domain.AzureBoardDTO;
import com.bemacro.integration.azure.specification.domain.AzureIterationDTO;
import com.bemacro.integration.azure.specification.domain.AzureWorkItemDTO;
import com.bemacro.integration.core.application.port.output.IntegrationSpecificationPort;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.Team;
import com.bemacro.integration.core.presentation.model.specification.WorkItem;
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
public class AzureDevOpsSpecificationService implements IntegrationSpecificationPort {

    private final ConnectionHandler connectionHandler;
    private final BoardHandler boardHandler;
    private final WorkItemHandler workItemHandler;
    private final SprintHandler sprintHandler;
    private final TeamHandler teamHandler;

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

    @Override
    public List<Sprint> listSprints(String url, String token, String boardId, String query) {
        String[] parts = parseOrganizationAndProject(url, boardId);
        return sprintHandler.listIterations(token, parts[0], parts[1]).stream()
                .map(i -> Sprint.builder()
                        .id(i.getId())
                        .name(i.getName())
                        .state(i.getAttributes() != null && i.getAttributes().getTimeFrame() != null 
                                ? i.getAttributes().getTimeFrame().toLowerCase() 
                                : "unknown")
                        .startDate(i.getAttributes() != null ? i.getAttributes().getStartDate() : null)
                        .endDate(i.getAttributes() != null ? i.getAttributes().getFinishDate() : null)
                        .boardId(boardId)
                        .build())
                .collect(Collectors.toList());
    }

    public List<AzureWorkItemDTO> getIterationWorkItems(String token, String organization, String project, String iterationId) {
        return sprintHandler.getIterationWorkItems(token, organization, project, iterationId);
    }

    /**
     * Lists all teams for a project (interface method).
     * Teams scope boards, iterations, and area paths.
     *
     * @param url        Base URL (contains organization info for Azure)
     * @param token      Auth token
     * @param projectKey Project key/name
     * @param query      Optional search query (not used for Azure)
     * @return List of teams
     */
    @Override
    public List<Team> listTeams(String url, String token, String projectKey, String query) {
        String[] parts = parseOrganizationAndProject(url, projectKey);
        return teamHandler.listTeams(token, parts[0], parts[1]);
    }

    /**
     * Lists all area paths for a project (interface method).
     * Returns flat list of area path strings (e.g., "Project\\Area1\\SubArea").
     *
     * @param url        Base URL (contains organization info for Azure)
     * @param token      Auth token
     * @param projectKey Project key/name
     * @return List of area path strings
     */
    @Override
    public List<String> listAreaPaths(String url, String token, String projectKey) {
        String[] parts = parseOrganizationAndProject(url, projectKey);
        return teamHandler.listAreaPaths(token, parts[0], parts[1]);
    }

    /**
     * Helper methods for organization/project (keeping for direct use).
     */
    public List<Team> listTeamsInternal(String token, String organization, String project) {
        return teamHandler.listTeams(token, organization, project);
    }

    public List<String> listAreaPathsInternal(String token, String organization, String project) {
        return teamHandler.listAreaPaths(token, organization, project);
    }

    /**
     * Parses organization and project from URL and projectKey.
     * URL format: https://dev.azure.com/{organization}
     * Returns [organization, project]
     */
    private String[] parseOrganizationAndProject(String url, String projectKey) {
        String organization = "";
        if (url != null && url.contains("dev.azure.com/")) {
            String afterDomain = url.substring(url.indexOf("dev.azure.com/") + 14);
            int slashIdx = afterDomain.indexOf('/');
            organization = slashIdx > 0 ? afterDomain.substring(0, slashIdx) : afterDomain;
        }
        return new String[]{organization, projectKey};
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("Azure DevOps Specification circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Azure DevOps Boards service is temporarily unavailable");
    }
}
