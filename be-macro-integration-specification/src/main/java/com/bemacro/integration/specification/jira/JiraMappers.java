package com.bemacro.integration.specification.jira;

import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.BoardStatus;
import com.bemacro.integration.core.presentation.model.specification.IssueType;
import com.bemacro.integration.core.presentation.model.specification.Priority;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.WorkItem;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Static mappers converting Jira JSON responses to canonical specification models.
 */
public final class JiraMappers {

    private JiraMappers() {
    }

    public static Project toProject(JsonNode node, JsonResponseParser parser) {
        return Project.builder()
                .id(parser.getString(node, "id"))
                .key(parser.getString(node, "key"))
                .name(parser.getString(node, "name"))
                .type(parser.getString(node, "projectTypeKey", "software"))
                .build();
    }

    public static Board toBoard(JsonNode node, JsonResponseParser parser) {
        JsonNode locationNode = node.path("location");
        return Board.builder()
                .id(String.valueOf(node.path("id").asLong()))
                .name(parser.getString(node, "name"))
                .type(parser.getString(node, "type", "board"))
                .projectKey(locationNode.isMissingNode() ? null : parser.getString(locationNode, "projectKey"))
                .projectId(locationNode.isMissingNode() ? null : String.valueOf(locationNode.path("projectId").asLong()))
                .build();
    }

    /**
     * Builds BoardConfig from Jira board configuration response.
     * Requires a pre-fetched status map (statusId -> BoardStatus) from /rest/api/3/status.
     */
    public static BoardConfig toBoardConfig(JsonNode configNode, String boardId,
                                            Map<String, BoardStatus> statusMap) {
        List<BoardStatus> boardStatuses = new ArrayList<>();
        List<IssueType> issueTypes = new ArrayList<>();
        List<Priority> priorities = new ArrayList<>();

        JsonNode columnsNode = configNode.path("columnConfig").path("columns");
        if (columnsNode.isArray()) {
            for (JsonNode column : columnsNode) {
                JsonNode columnStatuses = column.path("statuses");
                if (columnStatuses.isArray()) {
                    for (JsonNode statusRef : columnStatuses) {
                        String statusId = statusRef.path("id").asText();
                        BoardStatus boardStatus = statusMap.get(statusId);
                        if (boardStatus != null) {
                            boardStatuses.add(boardStatus);
                        }
                    }
                }
            }
        }

        return BoardConfig.builder()
                .boardId(boardId)
                .statuses(boardStatuses)
                .issueTypes(issueTypes)
                .priorities(priorities)
                .build();
    }

    public static Sprint toSprint(JsonNode node, JsonResponseParser parser, String boardId) {
        return Sprint.builder()
                .id(String.valueOf(node.path("id").asLong()))
                .name(parser.getString(node, "name"))
                .state(parser.getString(node, "state", "unknown"))
                .startDate(IntegrationParseUtils.parseTimestamp(parser.getString(node, "startDate", null)))
                .endDate(IntegrationParseUtils.parseTimestamp(parser.getString(node, "endDate", null)))
                .boardId(boardId)
                .build();
    }

    public static WorkItem toWorkItem(JsonNode node, JsonResponseParser parser, String projectKey) {
        JsonNode fieldsNode = node.path("fields");

        String issueKey = parser.getString(node, "key");
        String typeName = fieldsNode.path("issuetype").path("name").asText(null);
        String statusName = fieldsNode.path("status").path("name").asText(null);
        Instant updatedAt = IntegrationParseUtils.parseTimestamp(
                fieldsNode.path("updated").asText(null));

        Map<String, Object> fieldMap = buildFieldMap(fieldsNode, parser);

        return WorkItem.builder()
                .id(issueKey)
                .key(issueKey)
                .projectKey(projectKey)
                .type(typeName)
                .state(statusName)
                .updatedAt(updatedAt)
                .fields(fieldMap)
                .rawJsonPayload(node.toString())
                .build();
    }

    /**
     * Parses the Jira /rest/api/3/status response into a statusId -> BoardStatus map.
     */
    public static Map<String, BoardStatus> parseStatusMap(JsonNode statusArrayNode) {
        Map<String, BoardStatus> statusMap = new LinkedHashMap<>();
        if (statusArrayNode.isArray()) {
            for (JsonNode statusNode : statusArrayNode) {
                String statusId = statusNode.path("id").asText();
                String statusName = statusNode.path("name").asText();
                String categoryKey = statusNode.path("statusCategory").path("key").asText("undefined");
                statusMap.put(statusId, BoardStatus.builder()
                        .id(statusId)
                        .name(statusName)
                        .category(categoryKey)
                        .build());
            }
        }
        return statusMap;
    }

    private static Map<String, Object> buildFieldMap(JsonNode fieldsNode, JsonResponseParser parser) {
        Map<String, Object> fieldMap = new HashMap<>();
        fieldMap.put("summary", fieldsNode.path("summary").asText(null));
        fieldMap.put("issuetype", fieldsNode.path("issuetype").path("name").asText(null));
        fieldMap.put("status", fieldsNode.path("status").path("name").asText(null));
        fieldMap.put("priority", fieldsNode.path("priority").path("name").asText(null));
        fieldMap.put("assignee", fieldsNode.path("assignee").path("displayName").asText(null));
        fieldMap.put("reporter", fieldsNode.path("reporter").path("displayName").asText(null));
        fieldMap.put("created", fieldsNode.path("created").asText(null));
        fieldMap.put("updated", fieldsNode.path("updated").asText(null));
        fieldMap.put("resolution", fieldsNode.path("resolution").path("name").asText(null));

        JsonNode labelsNode = fieldsNode.path("labels");
        if (labelsNode.isArray()) {
            List<String> labels = new ArrayList<>();
            labelsNode.forEach(labelNode -> labels.add(labelNode.asText()));
            fieldMap.put("labels", labels);
        }

        return fieldMap;
    }
}
