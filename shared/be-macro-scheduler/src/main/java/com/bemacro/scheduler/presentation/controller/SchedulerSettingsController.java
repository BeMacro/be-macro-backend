package com.bemacro.scheduler.presentation.controller;

import com.bemacro.scheduler.application.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.application.dto.UpdateSchedulerSettingsRequest;
import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepositoryRegistry;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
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
    @RequirePermission("settings.scheduler.view")
    public ResponseEntity<ApiResponse<SchedulerSettingsDto>> getSchedulerSettings(@PathVariable String scope) {
        log.debug("Getting scheduler settings for scope: {}", scope);
        return registry.forScope(scope)
                .flatMap(SchedulerSettingsRepository::find)
                .map(dto -> ResponseEntity.ok(ApiResponse.success(dto)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping
    @RequirePermission("settings.scheduler.manage")
    public ResponseEntity<ApiResponse<SchedulerSettingsDto>> updateSchedulerSettings(
            @PathVariable String scope,
            @Valid @RequestBody UpdateSchedulerSettingsRequest request) {
        log.info("Updating scheduler settings for scope: {}", scope);
        return registry.forScope(scope)
                .map(repo -> ResponseEntity.ok(ApiResponse.success(repo.save(request))))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
