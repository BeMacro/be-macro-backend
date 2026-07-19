package com.bemacro.datasource.infrastructure.adapter.integration;

import com.bemacro.datasource.application.port.output.DatasourceQueryPort;
import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.domain.exception.DatasourceNotFoundException;
import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatasourceQueryPortAdapter implements DatasourceQueryPort {

    private final DatasourceRepository datasourceRepository;
    private final DatasourceService datasourceService;
    private final ObjectMapper objectMapper;

    private Datasource findById(UUID datasourceId) {
        return datasourceRepository.findById(datasourceId)
                .orElseThrow(() -> new DatasourceNotFoundException(datasourceId));
    }

    @Override
    public SCMType getScmType(UUID datasourceId) {
        Datasource datasource = findById(datasourceId);
        return datasource.getScmType();
    }

    @Override
    public String getToken(UUID datasourceId) {
        String token = datasourceService.getToken(datasourceId);
        if (Objects.isNull(token)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Token not found");
        }
        return token;
    }

    @Override
    public Map<String, String> getCredentials(UUID datasourceId) {
        Datasource datasource = findById(datasourceId);
        String credentialsJson = datasource.getCredentialsJson();
        if (StringUtils.isBlank(credentialsJson)) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(credentialsJson, new TypeReference<Map<String, String>>() {});
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            log.error("Failed to parse credentials JSON for datasource: {}", datasourceId, e);
            return Collections.emptyMap();
        }
    }

    @Override
    public String getUrl(UUID datasourceId) {
        Datasource ds = findById(datasourceId);
        if (Objects.isNull(ds.getUrl()) || Objects.isNull(ds.getUrl().getValue())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Datasource URL is not configured");
        }
        return ds.getUrl().getValue();
    }
}
