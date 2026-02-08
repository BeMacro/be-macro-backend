package com.bemacro.integration.core.adapter;

import com.bemacro.integration.core.model.specification.Board;
import com.bemacro.integration.core.model.specification.BoardConfig;
import com.bemacro.integration.core.model.specification.Project;
import com.bemacro.integration.core.model.specification.WorkItem;

import java.time.Instant;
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
}
