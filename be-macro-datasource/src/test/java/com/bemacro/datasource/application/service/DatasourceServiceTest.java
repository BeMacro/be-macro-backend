package com.bemacro.datasource.application.service;

import com.bemacro.datasource.application.port.output.DatasourceRelationRepository;
import com.bemacro.datasource.application.port.output.DatasourceRepository;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.domain.entity.DatasourceRelation;
import com.bemacro.datasource.domain.exception.DatasourceErrorCode;
import com.bemacro.datasource.domain.exception.DatasourceInUseException;
import com.bemacro.datasource.domain.exception.DatasourceException;
import com.bemacro.datasource.infrastructure.adapter.integration.IntegrationAdapterRegistry;
import com.bemacro.datasource.infrastructure.adapter.messaging.DatasourceEventProducer;
import com.bemacro.datasource.model.dto.credentials.GitHubCredentials;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.datasource.presentation.mapper.DatasourceMapper;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DatasourceServiceTest {

    @Mock
    private DatasourceRepository datasourceRepository;
    @Mock
    private DatasourceRelationRepository relationRepository;

    @Mock
    private IntegrationAdapterRegistry adapterRegistry; // Needed for verification
    @Mock
    private ObjectMapper objectMapper; // Needed for credentials
    @Mock
    private DatasourceEventProducer eventProducer;
    @Mock
    private IntegrationAdapter integrationAdapter;

    private DatasourceService datasourceService;
    private DatasourceMapper datasourceMapper = new DatasourceMapper();

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        datasourceService = new DatasourceService(
                datasourceRepository,
                relationRepository,
                datasourceMapper,
                adapterRegistry,
                objectMapper,
                eventProducer);
    }

    @Test
    void delete_WhenRelationsExist_ShouldThrowException() {
        // Arrange
        UUID datasourceId = UUID.randomUUID();
        Datasource datasource = new Datasource();
        datasource.setId(datasourceId);

        DatasourceRelation relation = new DatasourceRelation();
        relation.setDatasourceId(datasourceId);
        relation.setRelatedEntityId(UUID.randomUUID());
        relation.setRelatedEntityType("ANALYSIS");

        when(datasourceRepository.findById(datasourceId)).thenReturn(Optional.of(datasource));
        when(relationRepository.findAllByDatasourceId(datasourceId)).thenReturn(List.of(relation));

        // Act & Assert
        DatasourceInUseException exception = assertThrows(DatasourceInUseException.class,
                () -> datasourceService.delete(datasourceId));

        assertEquals(DatasourceErrorCode.DATASOURCE_IN_USE, exception.getDatasourceErrorCode());
        assertTrue(exception.getDependentItemNames().contains("ANALYSIS"));
        verify(relationRepository).findAllByDatasourceId(datasourceId);
        verify(datasourceRepository, never()).save(any());
    }

    @Test
    void delete_WhenNoRelations_ShouldSoftDelete() {
        // Arrange
        UUID datasourceId = UUID.randomUUID();
        Datasource datasource = new Datasource();
        datasource.setId(datasourceId);
        datasource.setStatus(DatasourceStatus.ACTIVE);

        when(datasourceRepository.findById(datasourceId)).thenReturn(Optional.of(datasource));
        when(relationRepository.findAllByDatasourceId(datasourceId)).thenReturn(Collections.emptyList());

        // Act
        datasourceService.delete(datasourceId);

        // Assert
        assertEquals(DatasourceStatus.INACTIVE, datasource.getStatus());
        verify(relationRepository).findAllByDatasourceId(datasourceId);
        verify(datasourceRepository).save(datasource);
    }

    @Test
    void create_WhenConnectionSucceeds_ShouldSave() throws JsonProcessingException {
        // Arrange
        CreateDatasourceRequest request = new CreateDatasourceRequest();
        request.setName("Test");
        request.setScmType(SCMType.GITHUB);
        request.setUrl("https://api.github.com");

        GitHubCredentials credentials = new GitHubCredentials();
        credentials.setToken("valid");
        request.setCredentials(credentials);

        Datasource datasourceEntity = new Datasource();
        datasourceEntity.setScmType(SCMType.GITHUB); // Set SCM Type to avoid NPEx when setting addonId

        when(objectMapper.writeValueAsString(any())).thenReturn("{\"token\":\"valid\"}");
        when(datasourceRepository.save(any(Datasource.class))).thenAnswer(i -> {
            Datasource d = i.getArgument(0);
            d.setId(UUID.randomUUID());
            return d;
        });

        // Act
        datasourceService.create(request);

        // Assert
        verify(datasourceRepository).save(any(Datasource.class));
    }
}
