package com.bemacro.scheduler.presentation.controller;

import com.bemacro.scheduler.application.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.application.dto.UpdateSchedulerSettingsRequest;
import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepositoryRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SchedulerSettingsControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private SchedulerSettingsRepositoryRegistry registry;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new SchedulerSettingsController(registry)).build();
    }

    @Test
    void getSchedulerSettings_returns404WhenScopeUnknown() throws Exception {
        when(registry.forScope("unknown-scope")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/settings/unknown-scope/scheduler"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getSchedulerSettings_returns404WhenRepositoryReturnsEmpty() throws Exception {
        SchedulerSettingsRepository repo = repositoryReturning(Optional.empty());
        when(registry.forScope("global-development")).thenReturn(Optional.of(repo));

        mockMvc.perform(get("/api/v1/settings/global-development/scheduler"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getSchedulerSettings_returns200WithDtoWhenFound() throws Exception {
        UUID id = UUID.randomUUID();
        SchedulerSettingsDto dto = SchedulerSettingsDto.builder()
                .id(id)
                .schedulerEnabled(true)
                .runIntervalMinutes(60)
                .build();
        SchedulerSettingsRepository repo = repositoryReturning(Optional.of(dto));
        when(registry.forScope("global-development")).thenReturn(Optional.of(repo));

        mockMvc.perform(get("/api/v1/settings/global-development/scheduler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.schedulerEnabled").value(true))
                .andExpect(jsonPath("$.data.runIntervalMinutes").value(60));
    }

    @Test
    void updateSchedulerSettings_returns404WhenScopeUnknown() throws Exception {
        when(registry.forScope("unknown")).thenReturn(Optional.empty());
        UpdateSchedulerSettingsRequest request = UpdateSchedulerSettingsRequest.builder()
                .runIntervalMinutes(30)
                .build();

        mockMvc.perform(put("/api/v1/settings/unknown/scheduler")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateSchedulerSettings_returns200AndSavesWhenScopeKnown() throws Exception {
        UUID id = UUID.randomUUID();
        SchedulerSettingsDto saved = SchedulerSettingsDto.builder()
                .id(id)
                .runIntervalMinutes(30)
                .build();
        SchedulerSettingsRepository repo = repositorySaving(saved);
        when(registry.forScope("global-development")).thenReturn(Optional.of(repo));
        UpdateSchedulerSettingsRequest request = UpdateSchedulerSettingsRequest.builder()
                .runIntervalMinutes(30)
                .build();

        mockMvc.perform(put("/api/v1/settings/global-development/scheduler")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.runIntervalMinutes").value(30));

        verify(repo).save(any(UpdateSchedulerSettingsRequest.class));
    }

    private static SchedulerSettingsRepository repositoryReturning(Optional<SchedulerSettingsDto> result) {
        SchedulerSettingsRepository repo = org.mockito.Mockito.mock(SchedulerSettingsRepository.class);
        when(repo.find()).thenReturn(result);
        return repo;
    }

    private static SchedulerSettingsRepository repositorySaving(SchedulerSettingsDto toReturn) {
        SchedulerSettingsRepository repo = org.mockito.Mockito.mock(SchedulerSettingsRepository.class);
        when(repo.save(any(UpdateSchedulerSettingsRequest.class))).thenReturn(toReturn);
        return repo;
    }
}
