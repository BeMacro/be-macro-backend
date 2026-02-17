package com.bemacro.integration.core.application.service;

import com.bemacro.integration.core.application.port.output.DatasourceIntegrationPort;
import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.Team;
import com.bemacro.integration.core.presentation.model.specification.WorkItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Query service for Specification integration operations.
 * Resolves datasource and delegates to the appropriate Specification adapter (Jira, Azure Boards).
 */
@Service
@RequiredArgsConstructor
public class SpecificationIntegrationQueryService {

    private final DatasourceIntegrationPort datasourceIntegrationPort;

    public List<Project> listProjects(UUID datasourceId, String query) {
        return datasourceIntegrationPort.resolveSpecificationAdapter(datasourceId)
                .listProjects(
                        datasourceIntegrationPort.getUrl(datasourceId),
                        datasourceIntegrationPort.getToken(datasourceId),
                        query);
    }

    public List<Board> listBoards(UUID datasourceId, String query) {
        return datasourceIntegrationPort.resolveSpecificationAdapter(datasourceId)
                .listBoards(
                        datasourceIntegrationPort.getUrl(datasourceId),
                        datasourceIntegrationPort.getToken(datasourceId),
                        query);
    }

    public BoardConfig getBoardConfiguration(UUID datasourceId, String boardId) {
        return datasourceIntegrationPort.resolveSpecificationAdapter(datasourceId)
                .getBoardConfiguration(
                        datasourceIntegrationPort.getUrl(datasourceId),
                        datasourceIntegrationPort.getToken(datasourceId),
                        boardId);
    }

    public List<Sprint> listSprints(UUID datasourceId, String boardId, String query) {
        return datasourceIntegrationPort.resolveSpecificationAdapter(datasourceId)
                .listSprints(
                        datasourceIntegrationPort.getUrl(datasourceId),
                        datasourceIntegrationPort.getToken(datasourceId),
                        boardId,
                        query);
    }

    public List<WorkItem> fetchWorkItems(UUID datasourceId, String projectKey, String boardId, Instant since) {
        return datasourceIntegrationPort.resolveSpecificationAdapter(datasourceId)
                .fetchWorkItems(
                        datasourceIntegrationPort.getUrl(datasourceId),
                        datasourceIntegrationPort.getToken(datasourceId),
                        projectKey,
                        boardId,
                        since);
    }

    public List<WorkItem> fetchWorkItemsWithOptions(UUID datasourceId, String projectKey, String boardId,
                                                     Instant since, Map<String, Object> options) {
        return datasourceIntegrationPort.resolveSpecificationAdapter(datasourceId)
                .fetchWorkItemsWithOptions(
                        datasourceIntegrationPort.getUrl(datasourceId),
                        datasourceIntegrationPort.getToken(datasourceId),
                        projectKey,
                        boardId,
                        since,
                        options);
    }

    public List<Team> listTeams(UUID datasourceId, String projectKey, String query) {
        return datasourceIntegrationPort.resolveSpecificationAdapter(datasourceId)
                .listTeams(
                        datasourceIntegrationPort.getUrl(datasourceId),
                        datasourceIntegrationPort.getToken(datasourceId),
                        projectKey,
                        query);
    }

    public List<String> listAreaPaths(UUID datasourceId, String projectKey) {
        return datasourceIntegrationPort.resolveSpecificationAdapter(datasourceId)
                .listAreaPaths(
                        datasourceIntegrationPort.getUrl(datasourceId),
                        datasourceIntegrationPort.getToken(datasourceId),
                        projectKey);
    }
}
