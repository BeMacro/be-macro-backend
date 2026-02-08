package com.bemacro.scheduler.infrastructure.config;

import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import com.bemacro.scheduler.presentation.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.presentation.request.UpdateSchedulerSettingsRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultSchedulerSettingsRepositoryRegistryTest {

    private DefaultSchedulerSettingsRepositoryRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new DefaultSchedulerSettingsRepositoryRegistry();
    }

    @Test
    void forScope_returnsEmptyWhenNothingRegistered() {
        assertThat(registry.forScope("any")).isEmpty();
    }

    @Test
    void register_andForScope_returnsRegisteredRepository() {
        SchedulerSettingsRepository repo = new StubRepository();
        registry.register("global-development", repo);

        assertThat(registry.forScope("global-development")).contains(repo);
        assertThat(registry.forScope("other")).isEmpty();
    }

    @Test
    void register_overwritesPreviousForSameScope() {
        SchedulerSettingsRepository first = new StubRepository();
        SchedulerSettingsRepository second = new StubRepository();
        registry.register("scope", first);
        registry.register("scope", second);

        assertThat(registry.forScope("scope")).contains(second);
    }

    @Test
    void multipleScopes_canBeRegisteredIndependently() {
        SchedulerSettingsRepository dev = new StubRepository();
        SchedulerSettingsRepository spec = new StubRepository();
        registry.register("global-development", dev);
        registry.register("specification", spec);

        assertThat(registry.forScope("global-development")).contains(dev);
        assertThat(registry.forScope("specification")).contains(spec);
    }

    private static class StubRepository implements SchedulerSettingsRepository {
        @Override
        public Optional<SchedulerSettingsDto> find() {
            return Optional.of(SchedulerSettingsDto.builder().id(UUID.randomUUID()).build());
        }

        @Override
        public SchedulerSettingsDto save(UpdateSchedulerSettingsRequest request) {
            return SchedulerSettingsDto.builder().id(UUID.randomUUID()).build();
        }
    }
}
