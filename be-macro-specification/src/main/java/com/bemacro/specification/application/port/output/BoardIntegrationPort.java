package com.bemacro.specification.application.port.output;

import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;
import com.bemacro.specification.presentation.dto.board.Board;
import com.bemacro.specification.presentation.dto.board.BoardConfig;
import com.bemacro.specification.presentation.dto.board.Project;
import com.bemacro.specification.presentation.dto.board.Sprint;
import com.bemacro.specification.presentation.dto.board.Team;
import com.bemacro.specification.presentation.dto.board.WorkItem;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Port for specification/board-centric integrations (Jira, Azure Boards).
 * All implementations return canonical types regardless of source platform.
 */
public interface BoardIntegrationPort {

    TestConnectionResponse testConnection(TestConnectionRequest request);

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