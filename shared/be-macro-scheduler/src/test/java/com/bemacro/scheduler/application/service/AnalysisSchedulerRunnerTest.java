package com.bemacro.scheduler.application.service;

import com.bemacro.scheduler.application.port.input.SchedulableAnalysisProvider;
import com.bemacro.scheduler.application.port.input.SchedulerRunIntervalProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class AnalysisSchedulerRunnerTest {

    @Mock
    private SchedulableAnalysisProvider provider;

    private AnalysisSchedulerRunner runner;

    @BeforeEach
    void setUp() {
        lenient().when(provider.getType()).thenReturn("TEST");
        runner = new AnalysisSchedulerRunner(List.of(provider), Optional.empty());
        ReflectionTestUtils.setField(runner, "fallbackRunIntervalMinutes", 60);
    }

    @Test
    void runDueAnalyses_doesNothingWhenNoProviders() {
        AnalysisSchedulerRunner emptyRunner = new AnalysisSchedulerRunner(List.of(), Optional.empty());
        ReflectionTestUtils.setField(emptyRunner, "fallbackRunIntervalMinutes", 60);

        emptyRunner.runDueAnalyses();

        verifyNoInteractions(provider);
    }

    @Test
    void runDueAnalyses_callsFindReadyForSyncAndTriggerSyncForDueIds() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        when(provider.findReadyForSync(any())).thenReturn(List.of(id1, id2));
        when(provider.findReadyForReanalysis(any())).thenReturn(List.of());

        runner.runDueAnalyses();

        ArgumentCaptor<Instant> instantCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(provider).findReadyForSync(instantCaptor.capture());
        verify(provider).triggerSync(eq(id1));
        verify(provider).triggerSync(eq(id2));
        verify(provider).findReadyForReanalysis(instantCaptor.capture());
        assertThat(instantCaptor.getAllValues()).hasSize(2);
    }

    @Test
    void runDueAnalyses_callsFindReadyForReanalysisAndTriggerReanalysisForDueIds() {
        when(provider.findReadyForSync(any())).thenReturn(List.of());
        UUID reanalysisId = UUID.randomUUID();
        when(provider.findReadyForReanalysis(any())).thenReturn(List.of(reanalysisId));

        runner.runDueAnalyses();

        verify(provider).findReadyForReanalysis(any());
        verify(provider).triggerReanalysis(eq(reanalysisId));
    }

    @Test
    void runDueAnalyses_continuesWhenProviderThrowsForFindReady() {
        when(provider.findReadyForSync(any())).thenThrow(new RuntimeException("db error"));

        runner.runDueAnalyses();

        verify(provider).findReadyForSync(any());
        verify(provider, never()).triggerSync(any());
    }

    @Test
    void runDueAnalyses_doesNotRunAgainBeforeIntervalElapsed() {
        when(provider.findReadyForSync(any())).thenReturn(List.of());
        when(provider.findReadyForReanalysis(any())).thenReturn(List.of());

        runner.runDueAnalyses();
        runner.runDueAnalyses();

        verify(provider, times(1)).findReadyForSync(any());
        verify(provider, times(1)).findReadyForReanalysis(any());
    }
}
