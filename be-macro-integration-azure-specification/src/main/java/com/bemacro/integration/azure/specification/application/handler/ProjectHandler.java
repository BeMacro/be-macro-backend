package com.bemacro.integration.azure.specification.application.handler;

import com.bemacro.integration.azure.specification.application.mapper.AzureProjectMapper;
import com.bemacro.integration.azure.specification.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

/**
 * Handler for Azure DevOps Project HTTP operations.
 * Uses {@link AzureProjectMapper} for JSON parsing.
 * Follows "First 100 + Search" pattern.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component("azureSpecificationProjectHandler")
@RequiredArgsConstructor
public class ProjectHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final AzureProjectMapper projectMapper;

    /**
     * Lists projects for an organization.
     * Follows "First 100 + Search" pattern.
     *
     * @param pat          Personal Access Token
     * @param organization Azure DevOps organization
     * @param query        Optional search query (filters by name)
     * @return List of projects
     */
    public List<AzureProjectDTO> listProjects(String pat, String organization, String query) {
        HttpHeaders headers = createHeaders(pat);
        String url = AzureDevOpsEndpoint.PROJECTS.toUrl(null, organization, null);

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            List<AzureProjectDTO> projects = projectMapper.mapProjectsListResponse(root, query);

            log.debug("Listed {} projects for organization {} (query: {})",
                    projects.size(), organization, query);
            return projects;

        } catch (Exception e) {
            log.error("Failed to list projects for organization {}", organization, e);
            return Collections.emptyList();
        }
    }

    private HttpHeaders createHeaders(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((":" + pat).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + auth);
        return headers;
    }

    /**
     * DTO for Azure DevOps Project.
     */
    public record AzureProjectDTO(
            String id,
            String name,
            String state,
            String description
    ) {}
}
