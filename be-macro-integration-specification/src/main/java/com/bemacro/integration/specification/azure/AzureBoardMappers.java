package com.bemacro.integration.specification.azure;

import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.BoardStatus;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.Team;
import com.bemacro.integration.core.presentation.model.specification.WorkItem;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Static mappers converting Azure DevOps JSON responses to canonical specification models.
 */
public final class AzureBoardMappers {

    private AzureBoardMappers() {
    }

    public static Project toProject(JsonNode node, JsonResponseParser parser) {
        String projectName = parser.getString(node, "name");
        return Project.builder()
                .id(parser.getString(node, "id"))
                .key(projectName)
                .name(projectName)
                .type("azure_devops")
                .build();
    }

    public static Board toBoard(JsonNode node, JsonResponseParser parser) {
        String boardName = parser.getString(node, "name");
        return Board.builder()
                .id(boardName)
                .name(boardName)
                .type("board")
                .build();
    }

    /**
     * Builds BoardConfig from Azure board detail response (with columns and stateMappings).
     */
    public static BoardConfig toBoardConfig(JsonNode boardDetailNode, String boardId,
                                            JsonResponseParser parser) {
        List<BoardStatus> statuses = new ArrayList<>();

        JsonNode columnsNode = boardDetailNode.path("columns");
        if (columnsNode.isArray()) {
            for (JsonNode column : columnsNode) {
                String columnName = parser.getString(column, "name");
                String columnType = parser.getString(column, "columnType", "inProgress");

                JsonNode stateMappings = column.path("stateMappings");
                if (stateMappings.isObject()) {
                    stateMappings.fieldNames().forEachRemaining(workItemType -> {
                        String stateName = stateMappings.path(workItemType).asText();
                        statuses.add(BoardStatus.builder()
                                .id(stateName)
                                .name(stateName)
                                .category(mapColumnTypeToCategory(columnType))
                                .build());
                    });
                }

                // Fallback: if no stateMappings, use column name as status
                if (!stateMappings.isObject() || stateMappings.isEmpty()) {
                    statuses.add(BoardStatus.builder()
                            .id(columnName)
                            .name(columnName)
                            .category(mapColumnTypeToCategory(columnType))
                            .build());
                }
            }
        }

        return BoardConfig.builder()
                .boardId(boardId)
                .statuses(statuses)
                .issueTypes(List.of())
                .priorities(List.of())
                .build();
    }

    public static Sprint toSprint(JsonNode node, JsonResponseParser parser, String boardId) {
        JsonNode attributes = node.path("attributes");
        String timeFrame = attributes.path("timeFrame").asText("current");
        String state = mapTimeFrameToState(timeFrame);

        return Sprint.builder()
                .id(parser.getString(node, "id"))
                .name(parser.getString(node, "name"))
                .state(state)
                .startDate(IntegrationParseUtils.parseTimestamp(attributes.path("startDate").asText(null)))
                .endDate(IntegrationParseUtils.parseTimestamp(attributes.path("finishDate").asText(null)))
                .boardId(boardId)
                .build();
    }

    public static Team toTeam(JsonNode node, JsonResponseParser parser,
                              String projectId, String projectName) {
        return Team.builder()
                .id(parser.getString(node, "id"))
                .name(parser.getString(node, "name"))
                .description(parser.getString(node, "description", ""))
                .projectId(projectId)
                .projectName(projectName)
                .build();
    }

    public static WorkItem toWorkItem(JsonNode node, JsonResponseParser parser, String projectKey) {
        JsonNode fieldsNode = node.path("fields");
        String workItemId = String.valueOf(node.path("id").asInt());

        String title = fieldsNode.path("System.Title").asText(null);
        String state = fieldsNode.path("System.State").asText(null);
        String workItemType = fieldsNode.path("System.WorkItemType").asText(null);
        Instant changedDate = IntegrationParseUtils.parseTimestamp(
                fieldsNode.path("System.ChangedDate").asText(null));

        Map<String, Object> fieldMap = buildFieldMap(fieldsNode);

        return WorkItem.builder()
                .id(workItemId)
                .key(workItemId)
                .projectKey(projectKey)
                .type(workItemType)
                .state(state)
                .updatedAt(changedDate)
                .fields(fieldMap)
                .rawJsonPayload(node.toString())
                .build();
    }

    /**
     * Recursively flattens an Azure classification node tree into full path strings.
     */
    public static List<String> flattenAreaPaths(JsonNode treeNode, String parentPath) {
        List<String> paths = new ArrayList<>();
        String currentName = treeNode.path("name").asText("");
        String fullPath = parentPath.isEmpty() ? currentName : parentPath + "\\" + currentName;

        paths.add(fullPath);

        JsonNode children = treeNode.path("children");
        if (children.isArray()) {
            for (JsonNode child : children) {
                paths.addAll(flattenAreaPaths(child, fullPath));
            }
        }

        return paths;
    }

    // ==================== Helpers ====================

    private static String mapColumnTypeToCategory(String columnType) {
        return switch (columnType) {
            case "incoming" -> "new";
            case "outgoing" -> "done";
            default -> "indeterminate";
        };
    }

    private static String mapTimeFrameToState(String timeFrame) {
        return switch (timeFrame) {
            case "past" -> "closed";
            case "current" -> "active";
            case "future" -> "future";
            default -> timeFrame;
        };
    }

    private static Map<String, Object> buildFieldMap(JsonNode fieldsNode) {
        Map<String, Object> fieldMap = new HashMap<>();
        fieldsNode.fieldNames().forEachRemaining(fieldName -> {
            JsonNode value = fieldsNode.path(fieldName);
            if (value.isTextual()) {
                fieldMap.put(fieldName, value.asText());
            } else if (value.isNumber()) {
                fieldMap.put(fieldName, value.numberValue());
            } else if (value.isBoolean()) {
                fieldMap.put(fieldName, value.asBoolean());
            } else if (!value.isNull() && !value.isMissingNode()) {
                fieldMap.put(fieldName, value.toString());
            }
        });
        return fieldMap;
    }
}
