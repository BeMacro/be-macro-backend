package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.github.domain.GitHubEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles organization listing for GitHub.
 */
@Slf4j
@Component("githubOrganizationHandler")
@RequiredArgsConstructor
public class OrganizationHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    public List<OrganizationResponse> listOrganizations(String token, String username) {
        List<OrganizationResponse> organizations = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        // Add user's personal account as first "organization"
        organizations.add(OrganizationResponse.builder()
                .id(username)
                .name(username + " (personal)")
                .repositoryCount(0)
                .build());

        // Fetch actual organizations
        String url = GitHubEndpoint.USER_ORGS.toUrl(null) + "?per_page=100";

        try {
            String response = httpClient.get(url, headers);
            JsonNode orgsArray = jsonParser.parse(response);

            for (JsonNode orgNode : orgsArray) {
                organizations.add(OrganizationResponse.builder()
                        .id(orgNode.get("login").asText())
                        .name(orgNode.get("login").asText())
                        .avatarUrl(jsonParser.getString(orgNode, "avatar_url"))
                        .repositoryCount(0)
                        .build());
            }
        } catch (Exception e) {
            log.error("Failed to fetch organizations", e);
        }

        return organizations;
    }

    private HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        return headers;
    }
}
