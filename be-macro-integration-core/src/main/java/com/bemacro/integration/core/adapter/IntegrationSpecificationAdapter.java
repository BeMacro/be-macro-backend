package com.bemacro.integration.core.adapter;

import com.bemacro.integration.core.model.specification.Board;
import com.bemacro.integration.core.model.specification.BoardConfig;
import com.bemacro.integration.core.model.specification.Project;
import com.bemacro.integration.core.model.specification.Sprint;
import com.bemacro.integration.core.model.specification.Team;
import com.bemacro.integration.core.model.specification.WorkItem;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

/**
 * Adapter for specification/board-centric integrations (e.g. Jira, Azure Boards).
 * Extends {@link IntegrationAdapter}; used by specification analysis for projects, boards and board config.
 * All implementations return canonical types (Project, Board, BoardConfig, WorkItem) regardless of source.
 */
public interface IntegrationSpecificationAdapter extends IntegrationAdapter {

    /**
     * List projects with optional search query.
     * Follows "First 100 + Search" pattern.
     */
    List<Project> listProjects(String url, String token, String query);

    /**
     * List boards with optional search query.
     * Follows "First 100 + Search" pattern.
     */
    List<Board> listBoards(String url, String token, String query);

    /**
     * Get configuration (statuses, issue types) for a specific board.
     */
    BoardConfig getBoardConfiguration(String url, String token, String boardId);

    /**
     * List sprints for a board (Scrum boards only).
     * Follows "First 100 + Search" pattern.
     * Default implementation returns empty list for platforms without sprint concept.
     *
     * @param url     Base URL
     * @param token   Auth token
     * @param boardId Board ID
     * @param query   Optional search query
     * @return List of sprints (empty for non-scrum boards)
     */
    default List<Sprint> listSprints(String url, String token, String boardId, String query) {
        return Collections.emptyList();
    }

    /**
     * Fetches work items (including history/changelog) for sync.
     * Returns canonical {@link WorkItem} list; Jira and Azure map their native format to this type.
     *
     * @param url        Base URL
     * @param token      Auth token
     * @param projectKey Project Key (e.g. PROJ) - Primary filter
     * @param boardId    Board ID (Optional) - Secondary filter if needed
     * @param since      Incremental sync timestamp (fetch only updated > since). Null for full sync.
     * @return List of work items in canonical format
     */
    List<WorkItem> fetchWorkItems(String url, String token, String projectKey, String boardId, Instant since);

    /**
     * Fetches work items with platform-specific options.
     * Default implementation ignores options and delegates to basic fetchWorkItems.
     *
     * @param url        Base URL
     * @param token      Auth token
     * @param projectKey Project Key
     * @param boardId    Board ID (Optional)
     * @param since      Incremental sync timestamp
     * @param options    Platform-specific options (e.g., team, areaPaths for Azure DevOps)
     * @return List of work items in canonical format
     */
    default List<WorkItem> fetchWorkItemsWithOptions(
            String url, String token, String projectKey, String boardId, Instant since, java.util.Map<String, Object> options) {
        return fetchWorkItems(url, token, projectKey, boardId, since);
    }

    // ═══════════════════════════════════════════════════════════════
    // AZURE DEVOPS SPECIFIC (default empty implementations)
    // ═══════════════════════════════════════════════════════════════

    /**
     * Lists teams for a project (Azure DevOps only).
     * Default implementation returns empty list for platforms without team concept.
     *
     * @param url        Base URL
     * @param token      Auth token
     * @param projectKey Project key/name
     * @param query      Optional search query
     * @return List of teams (empty for non-Azure platforms)
     */
    default List<Team> listTeams(String url, String token, String projectKey, String query) {
        return Collections.emptyList();
    }

    /**
     * Lists area paths for a project (Azure DevOps only).
     * Default implementation returns empty list for platforms without area path concept.
     *
     * @param url        Base URL
     * @param token      Auth token
     * @param projectKey Project key/name
     * @return List of area path strings (empty for non-Azure platforms)
     */
    default List<String> listAreaPaths(String url, String token, String projectKey) {
        return Collections.emptyList();
    }
}
