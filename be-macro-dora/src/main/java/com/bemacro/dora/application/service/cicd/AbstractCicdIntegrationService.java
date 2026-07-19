package com.bemacro.dora.application.service.cicd;

import com.bemacro.dora.application.port.output.CicdIntegrationPort;
import com.bemacro.http.client.IntegrationHttpClient;
import com.bemacro.http.parser.JsonResponseParser;
import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;

import com.bemacro.exception.BusinessException;
import java.util.List;

@Slf4j
public abstract class AbstractCicdIntegrationService implements CicdIntegrationPort {

    protected final IntegrationHttpClient httpClient;
    protected final JsonResponseParser jsonParser;

    protected AbstractCicdIntegrationService(IntegrationHttpClient httpClient, JsonResponseParser jsonParser) {
        this.httpClient = httpClient;
        this.jsonParser = jsonParser;
    }

    @Override
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        try {
            String token = extractToken(request);
            HttpHeaders headers = createAuthHeaders(token);
            String url = getTestConnectionEndpoint(request.getUrl());
            httpClient.get(url, headers);
            return TestConnectionResponse.builder()
                    .connected(true)
                    .message(getPlatformName() + " connection successful")
                    .build();
        } catch (BusinessException e) {
            log.error("{} connection test failed", getPlatformName(), e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message(getPlatformName() + " connection failed: " + e.getMessage())
                    .build();
        }
    }

    protected String extractToken(TestConnectionRequest request) {
        if (MapUtils.isEmpty(request.getCredentials())) {
            return null;
        }
        for (String key : List.of("token", "personalAccessToken", "appPassword")) {
            String value = request.getCredentials().get(key);
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return request.getCredentials().values().stream()
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(null);
    }

    protected abstract String getPlatformName();

    protected abstract HttpHeaders createAuthHeaders(String token);

    protected abstract String getTestConnectionEndpoint(String baseUrl);
}