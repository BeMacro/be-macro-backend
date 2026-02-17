package com.bemacro.integration.bitbucket.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.bitbucket.domain.BitbucketEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles workspace listing for Bitbucket.
 */
@Slf4j
@Component("bitbucketWorkspaceHandler")
@RequiredArgsConstructor
public class WorkspaceHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    public List<OrganizationResponse> listWorkspaces(String token) {
        List<OrganizationResponse> workspaces = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        String url = BitbucketEndpoint.WORKSPACES.toUrl(null);
        
        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.get("values");

            if (values != null && values.isArray()) {
                for (JsonNode wsNode : values) {
                    workspaces.add(OrganizationResponse.builder()
                            .id(wsNode.get("slug").asText())
                            .name(wsNode.get("name").asText())
                            .avatarUrl(jsonParser.getString(wsNode.path("links").path("avatar"), "href"))
                            .repositoryCount(0)
                            .build());
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch workspaces", e);
        }

        return workspaces;
    }

    private HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }
}
