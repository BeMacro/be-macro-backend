package com.bemacro.specification.application.service;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.domain.exception.DatasourceNotFoundException;
import com.bemacro.integration.core.application.port.output.IntegrationSpecificationPort;
import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.Team;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Specification module's own discovery service for boards/projects/config.
 * Used only by specification/board-centric integrations (e.g. Jira, Azure Boards).
 * Separation of concerns: this is not "SCM discovery"; source code discovery
 * lives in server/git (ScmIntegrationPort, repositories/commits/PRs).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SpecificationDiscoveryService {

    private final DatasourceRepository datasourceRepository;
    private final DatasourceService datasourceService;
    private final Map<String, IntegrationSpecificationPort> specificationAdapters;

    public List<Project> listProjects(UUID datasourceId, String query) {
        Datasource datasource = getDatasource(datasourceId);
        IntegrationSpecificationPort adapter = getSpecAdapter(datasource);
        String url = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;
        String token = datasourceService.getToken(datasourceId);
        return adapter.listProjects(url, token, query);
    }

    public List<Board> listBoards(UUID datasourceId, String query) {
        Datasource datasource = getDatasource(datasourceId);
        IntegrationSpecificationPort adapter = getSpecAdapter(datasource);
        String url = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;
        String token = datasourceService.getToken(datasourceId);
        return adapter.listBoards(url, token, query);
    }

    public BoardConfig getBoardConfiguration(UUID datasourceId, String boardId) {
        Datasource datasource = getDatasource(datasourceId);
        IntegrationSpecificationPort adapter = getSpecAdapter(datasource);
        String url = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;
        String token = datasourceService.getToken(datasourceId);
        return adapter.getBoardConfiguration(url, token, boardId);
    }

    /**
     * List sprints for a board (Scrum boards only).
     */
    public List<Sprint> listSprints(UUID datasourceId, String boardId, String query) {
        Datasource datasource = getDatasource(datasourceId);
        IntegrationSpecificationPort adapter = getSpecAdapter(datasource);
        String url = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;
        String token = datasourceService.getToken(datasourceId);
        return adapter.listSprints(url, token, boardId, query);
    }

    // ═══════════════════════════════════════════════════════════════
    // AZURE DEVOPS SPECIFIC
    // ═══════════════════════════════════════════════════════════════

    /**
     * List teams for a project (Azure DevOps only).
     * For Jira, returns empty list.
     */
    public List<Team> listTeams(UUID datasourceId, String projectKey, String query) {
        Datasource datasource = getDatasource(datasourceId);
        IntegrationSpecificationPort adapter = getSpecAdapter(datasource);
        String url = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;
        String token = datasourceService.getToken(datasourceId);
        return adapter.listTeams(url, token, projectKey, query);
    }

    /**
     * List area paths for a project (Azure DevOps only).
     * For Jira, returns empty list.
     */
    public List<String> listAreaPaths(UUID datasourceId, String projectKey) {
        Datasource datasource = getDatasource(datasourceId);
        IntegrationSpecificationPort adapter = getSpecAdapter(datasource);
        String url = datasource.getUrl() != null ? datasource.getUrl().getValue() : null;
        String token = datasourceService.getToken(datasourceId);
        return adapter.listAreaPaths(url, token, projectKey);
    }

    private Datasource getDatasource(UUID id) {
        return datasourceRepository.findById(id)
                .orElseThrow(() -> new DatasourceNotFoundException(id));
    }

    private IntegrationSpecificationPort getSpecAdapter(Datasource datasource) {
        String adapterName = datasource.getScmType().getAdapterName();
        IntegrationSpecificationPort adapter = specificationAdapters.get(adapterName);
        Assert.notNull(adapter, ErrorCode.BAD_REQUEST, "error.unsupportedIntegration",
                datasource.getScmType());
        return adapter;
    }
}
