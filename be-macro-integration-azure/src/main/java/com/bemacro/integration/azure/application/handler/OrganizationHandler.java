package com.bemacro.integration.azure.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Handles organization listing for Azure DevOps.
 */
@Slf4j
@Component("azureOrganizationHandler")
@RequiredArgsConstructor
public class OrganizationHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    private static final String ACCOUNTS_URL = "https://app.vssps.visualstudio.com/_apis/accounts?api-version=7.1";

    public List<OrganizationResponse> listOrganizations(String pat, String memberId) {
        List<OrganizationResponse> organizations = new ArrayList<>();
        HttpHeaders headers = createHeaders(pat);

        String url = ACCOUNTS_URL + "&memberId=" + memberId;
        
        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode accounts = root.get("value");

            if (accounts != null && accounts.isArray()) {
                for (JsonNode accountNode : accounts) {
                    organizations.add(OrganizationResponse.builder()
                            .id(accountNode.get("accountName").asText())
                            .name(accountNode.get("accountName").asText())
                            .repositoryCount(0)
                            .build());
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch organizations", e);
        }

        return organizations;
    }

    private HttpHeaders createHeaders(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((":" + pat).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + auth);
        return headers;
    }
}
