package com.bemacro.scheduler.application.port.output;

import java.util.Optional;

/**
 * Registry that maps a scope (e.g. "global-development", "specification") to a
 * {@link SchedulerSettingsRepository}. Modules that implement the scheduler port
 * register their adapter for their scope(s); the central scheduler controller
 * uses this registry to route GET/PUT by path scope.
 *
 * @author Omer Karabas
 */
public interface SchedulerSettingsRepositoryRegistry {

    /**
     * Registers a repository for the given scope. Called by each integrating module
     * (e.g. git for "global-development", specification for "specification").
     */
    void register(String scope, SchedulerSettingsRepository repository);

    /**
     * Returns the repository for the given scope, if one was registered.
     */
    Optional<SchedulerSettingsRepository> forScope(String scope);
}
