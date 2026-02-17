package com.bemacro.integration.gitlab.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.gitlab.domain.GitLabEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles group listing for GitLab.
 */
@Slf4j
@Component("gitlabGroupHandler")
@RequiredArgsConstructor
public class GroupHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    public List<OrganizationResponse> listGroups(String token, String userId, String username) {
        List<OrganizationResponse> groups = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        // Add personal namespace
        groups.add(OrganizationResponse.builder()
                .id(userId)
                .name(username + " (personal)")
                .repositoryCount(0)
                .build());

        // Fetch groups
        String url = GitLabEndpoint.GROUPS.toUrl(null) + "?per_page=100&min_access_level=10";
        
        try {
            String response = httpClient.get(url, headers);
            JsonNode groupsArray = jsonParser.parse(response);

            for (JsonNode groupNode : groupsArray) {
                groups.add(OrganizationResponse.builder()
                        .id(String.valueOf(groupNode.get("id").asLong()))
                        .name(groupNode.get("full_path").asText())
                        .avatarUrl(jsonParser.getString(groupNode, "avatar_url"))
                        .repositoryCount(0)
                        .build());
            }
        } catch (Exception e) {
            log.error("Failed to fetch groups", e);
        }

        return groups;
    }

    private HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("PRIVATE-TOKEN", token);
        return headers;
    }
}
