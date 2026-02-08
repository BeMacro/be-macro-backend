package com.bemacro.git.infrastructure.adapter.web;

import com.bemacro.git.application.port.input.DevelopmentSettingsUseCase;
import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.git.infrastructure.adapter.web.mapper.GlobalDevelopmentSettingsMapper;
import com.bemacro.scheduler.model.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.model.request.UpdateSchedulerSettingsRequest;
import com.bemacro.settings.model.dto.GlobalDevelopmentSettingsDto;
import com.bemacro.settings.model.dto.UpdateGlobalDevelopmentSettingsRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for global development analysis settings.
 * Admin-level settings management for Development domain.
 *
 * @author Omer Karabas
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/settings/global-development")
@RequiredArgsConstructor
public class GlobalSettingsController {

    private final DevelopmentSettingsUseCase developmentSettingsUseCase;
    private final GlobalDevelopmentSettingsMapper mapper;

    /**
     * Gets current global development settings.
     */
    @GetMapping
    public ResponseEntity<GlobalDevelopmentSettingsDto> getGlobalSettings() {
        log.debug("Getting global development settings");

        GlobalDevelopmentAnalysisSettings settings = developmentSettingsUseCase.getGlobalSettings();
        return ResponseEntity.ok(mapper.toDto(settings));
    }

    /**
     * Updates global development settings.
     * Only provided fields are updated, null fields are ignored.
     */
    @PutMapping
    public ResponseEntity<GlobalDevelopmentSettingsDto> updateGlobalSettings(
            @Valid @RequestBody UpdateGlobalDevelopmentSettingsRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        log.info("Updating global development settings by user: {}", userId);

        GlobalDevelopmentAnalysisSettings updated = developmentSettingsUseCase.updateGlobalSettings(
                request.toCommand(userId));

        return ResponseEntity.ok(mapper.toDto(updated));
    }

    /**
     * Resets global settings to factory defaults.
     */
    @PostMapping("/reset")
    public ResponseEntity<GlobalDevelopmentSettingsDto> resetToDefaults(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        log.info("Resetting global development settings to defaults by user: {}", userId);

        GlobalDevelopmentAnalysisSettings reset = developmentSettingsUseCase.resetToDefaults();
        return ResponseEntity.ok(mapper.toDto(reset));
    }

    // ============ Scheduler Settings (own DTO/contract; same structure for specification etc., only path differs) ============

    /**
     * Gets scheduler settings for this scope (development). Analyses can override when schedulerOverrideAllowed is true.
     */
    @GetMapping("/scheduler")
    public ResponseEntity<SchedulerSettingsDto> getSchedulerSettings() {
        log.debug("Getting development scheduler settings");
        return ResponseEntity.ok(developmentSettingsUseCase.getSchedulerSettings());
    }

    /**
     * Updates scheduler settings (PATCH-style). Defines how often analyses run (e.g. every 15 min, 20 min) and how often the runner checks.
     */
    @PutMapping("/scheduler")
    public ResponseEntity<SchedulerSettingsDto> updateSchedulerSettings(
            @Valid @RequestBody UpdateSchedulerSettingsRequest request) {
        log.info("Updating development scheduler settings");
        return ResponseEntity.ok(developmentSettingsUseCase.updateSchedulerSettings(request));
    }
}
