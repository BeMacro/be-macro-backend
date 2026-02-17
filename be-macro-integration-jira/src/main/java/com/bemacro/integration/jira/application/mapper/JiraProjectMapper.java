package com.bemacro.integration.jira.application.mapper;

import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.jira.application.handler.ProjectHandler.JiraProject;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Maps Jira Project JSON responses to DTOs.
 * Separates parsing logic from HTTP handling.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JiraProjectMapper {

    private final JsonResponseParser jsonParser;

    /**
     * Maps projects list response to list of JiraProject.
     */
    public List<JiraProject> mapProjectsResponse(JsonNode root) {
        List<JiraProject> projects = new ArrayList<>();
        JsonNode values = root.get("values");

        if (values != null && values.isArray()) {
            for (JsonNode node : values) {
                projects.add(mapProject(node));
            }
        }
        return projects;
    }

    /**
     * Maps a single project JSON node to DTO.
     */
    public JiraProject mapProject(JsonNode node) {
        return new JiraProject(
                jsonParser.getString(node, "id"),
                jsonParser.getString(node, "key"),
                jsonParser.getString(node, "name"),
                jsonParser.getString(node, "projectTypeKey")
        );
    }
}
