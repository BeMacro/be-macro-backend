package com.bemacro.platform.datasource.service;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.exception.base.BusinessException;
import com.bemacro.exception.model.ErrorCode;
import com.bemacro.platform.datasource.domain.entity.Datasource;
import com.bemacro.platform.datasource.dto.request.CreateDatasourceRequest;
import com.bemacro.platform.datasource.dto.response.DatasourceResponse;
import com.bemacro.platform.datasource.mapper.DatasourceMapper;
import com.bemacro.platform.datasource.repository.DatasourceRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.bemacro.platform.history.event.DatasourceHistoryEvent;
import com.bemacro.platform.history.domain.enums.HistoryEventType;
import com.bemacro.platform.history.domain.enums.HistoryStatus;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class DatasourceService {

    private final DatasourceRepository datasourceRepository;
    private final DatasourceMapper datasourceMapper;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public DatasourceResponse create(CreateDatasourceRequest request) {
        log.info("Creating datasource: {} type: {}", request.getName(), request.getScmType());

        if (datasourceRepository.existsByNameAndEnabledTrue(request.getName())) {
            throw new BusinessException(ErrorCode.DATASOURCE_ALREADY_EXISTS,
                    "Datasource with name already exists: " + request.getName());
        }

        Datasource datasource = datasourceMapper.toEntity(request);

        // Handle credentials (basic JSON serialization for now)
        try {
            datasource.setCredentialsJson(objectMapper.writeValueAsString(request.getCredentials()));
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Failed to serialize credentials");
        }

        // Handle default datasource logic
        if (Boolean.TRUE.equals(request.isDefaultDatasource())) {
            // TODO: Unset other default datasources of same type logic (future)
        }

        Datasource saved = datasourceRepository.save(datasource);
        log.info("Datasource created with id: {}", saved.getId());

        eventPublisher.publishEvent(DatasourceHistoryEvent.builder()
                .datasourceId(saved.getId())
                .eventType(HistoryEventType.DATASOURCE_CREATED)
                .status(HistoryStatus.SUCCESS)
                .message("Datasource created: " + saved.getName())
                .triggerUser("system") // TODO: get from security context
                .build());

        return datasourceMapper.toResponse(saved);
    }

    public DatasourceResponse getById(UUID id) {
        return datasourceRepository.findByIdAndEnabledTrue(id)
                .map(datasourceMapper::toResponse)
                .orElseThrow(
                        () -> new BusinessException(ErrorCode.DATASOURCE_NOT_FOUND, "Datasource not found: " + id));
    }

    public List<DatasourceResponse> findAll() {
        return datasourceRepository.findByEnabledTrue().stream()
                .map(datasourceMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void delete(UUID id) {
        Datasource datasource = datasourceRepository.findByIdAndEnabledTrue(id)
                .orElseThrow(
                        () -> new BusinessException(ErrorCode.DATASOURCE_NOT_FOUND, "Datasource not found: " + id));

        // Soft delete
        // TODO: Get actual user from security context
        datasource.softDelete("system", null);
        datasourceRepository.save(datasource);
        log.info("Datasource soft deleted: {}", id);

        eventPublisher.publishEvent(DatasourceHistoryEvent.builder()
                .datasourceId(datasource.getId())
                .eventType(HistoryEventType.DATASOURCE_DELETED)
                .status(HistoryStatus.SUCCESS)
                .message("Datasource deleted: " + datasource.getName())
                .triggerUser("system")
                .build());
    }
}
