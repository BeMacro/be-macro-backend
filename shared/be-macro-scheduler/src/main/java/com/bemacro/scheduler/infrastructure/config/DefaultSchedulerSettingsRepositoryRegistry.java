package com.bemacro.scheduler.infrastructure.config;

import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepositoryRegistry;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default in-memory registry for scope → {@link SchedulerSettingsRepository}.
 * Integrating modules register their adapter in their own {@code @Configuration}.
 *
 * @author Omer Karabas
 */
@Component
public class DefaultSchedulerSettingsRepositoryRegistry implements SchedulerSettingsRepositoryRegistry {

    private final Map<String, SchedulerSettingsRepository> byScope = new ConcurrentHashMap<>();

    @Override
    public void register(String scope, SchedulerSettingsRepository repository) {
        byScope.put(scope, repository);
    }

    @Override
    public Optional<SchedulerSettingsRepository> forScope(String scope) {
        return Optional.ofNullable(byScope.get(scope));
    }
}
