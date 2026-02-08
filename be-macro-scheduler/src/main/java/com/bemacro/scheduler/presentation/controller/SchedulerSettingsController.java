package com.bemacro.scheduler.presentation.controller;

import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepositoryRegistry;
import com.bemacro.scheduler.presentation.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.presentation.request.UpdateSchedulerSettingsRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Central REST contract for scheduler settings. Scope is taken from the path;
 * each integrating module registers its {@link SchedulerSettingsRepository} for
 * a scope (e.g. "global-development", "specification"). One place to learn and
 * extend: add a new module → implement the port and register for a scope.
 *
 * @author Omer Karabas
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/settings/{scope}/scheduler")
@RequiredArgsConstructor
public class SchedulerSettingsController {

    private final SchedulerSettingsRepositoryRegistry registry;

    @GetMapping
    public ResponseEntity<SchedulerSettingsDto> getSchedulerSettings(@PathVariable String scope) {
        log.debug("Getting scheduler settings for scope: {}", scope);
        return registry.forScope(scope)
                .flatMap(SchedulerSettingsRepository::find)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping
    public ResponseEntity<SchedulerSettingsDto> updateSchedulerSettings(
            @PathVariable String scope,
            @Valid @RequestBody UpdateSchedulerSettingsRequest request) {
        log.info("Updating scheduler settings for scope: {}", scope);
        return registry.forScope(scope)
                .map(repo -> ResponseEntity.ok(repo.save(request)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
