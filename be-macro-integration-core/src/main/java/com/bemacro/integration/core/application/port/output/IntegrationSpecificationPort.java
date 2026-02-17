package com.bemacro.integration.core.application.port.output;

import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.Team;
import com.bemacro.integration.core.presentation.model.specification.WorkItem;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Port for specification/board-centric integrations (Jira, Azure Boards).
 * All implementations return canonical types regardless of source platform.
 */
public interface IntegrationSpecificationPort extends IntegrationPort {

    List<Project> listProjects(String url, String token, String query);

    List<Board> listBoards(String url, String token, String query);

    BoardConfig getBoardConfiguration(String url, String token, String boardId);

    default List<Sprint> listSprints(String url, String token, String boardId, String query) {
        return Collections.emptyList();
    }

    List<WorkItem> fetchWorkItems(String url, String token, String projectKey, String boardId, Instant since);

    default List<WorkItem> fetchWorkItemsWithOptions(
            String url, String token, String projectKey, String boardId, Instant since, Map<String, Object> options) {
        return fetchWorkItems(url, token, projectKey, boardId, since);
    }

    default List<Team> listTeams(String url, String token, String projectKey, String query) {
        return Collections.emptyList();
    }

    default List<String> listAreaPaths(String url, String token, String projectKey) {
        return Collections.emptyList();
    }
}
