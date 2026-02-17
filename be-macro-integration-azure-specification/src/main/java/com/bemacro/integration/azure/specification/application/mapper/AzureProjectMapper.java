package com.bemacro.integration.azure.specification.application.mapper;

import com.bemacro.integration.azure.specification.application.handler.ProjectHandler.AzureProjectDTO;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Maps Azure DevOps Project JSON responses to DTOs.
 * Separates parsing logic from HTTP handling.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AzureProjectMapper {

    private final JsonResponseParser jsonParser;

    /**
     * Maps projects list response to list of AzureProjectDTO.
     * Applies optional search filter.
     */
    public List<AzureProjectDTO> mapProjectsListResponse(JsonNode root, String query) {
        List<AzureProjectDTO> projects = new ArrayList<>();
        JsonNode values = root.get("value");
        if (values != null && values.isArray()) {
            for (JsonNode node : values) {
                AzureProjectDTO project = mapProject(node);

                // Apply search filter if query is provided
                if (StringUtils.isNotBlank(query)) {
                    if (project.name() != null &&
                        project.name().toLowerCase().contains(query.toLowerCase())) {
                        projects.add(project);
                    }
                } else {
                    projects.add(project);
                }
            }
        }
        return projects;
    }

    /**
     * Maps a single project JSON node to DTO.
     */
    public AzureProjectDTO mapProject(JsonNode node) {
        return new AzureProjectDTO(
                jsonParser.getString(node, "id"),
                jsonParser.getString(node, "name"),
                jsonParser.getString(node, "state"),
                jsonParser.getString(node, "description")
        );
    }
}
