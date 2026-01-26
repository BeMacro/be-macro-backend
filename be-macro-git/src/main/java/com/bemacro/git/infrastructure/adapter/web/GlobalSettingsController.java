package com.bemacro.git.infrastructure.adapter.web;

import com.bemacro.git.application.port.input.DevelopmentSettingsUseCase;
import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.git.infrastructure.adapter.web.dto.GlobalSettingsDto;
import com.bemacro.git.infrastructure.adapter.web.dto.UpdateGlobalSettingsRequest;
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

    /**
     * Gets current global development settings.
     */
    @GetMapping
    public ResponseEntity<GlobalSettingsDto> getGlobalSettings() {
        log.debug("Getting global development settings");

        GlobalDevelopmentAnalysisSettings settings = developmentSettingsUseCase.getGlobalSettings();
        return ResponseEntity.ok(GlobalSettingsDto.from(settings));
    }

    /**
     * Updates global development settings.
     * Only provided fields are updated, null fields are ignored.
     */
    @PutMapping
    public ResponseEntity<GlobalSettingsDto> updateGlobalSettings(
            @Valid @RequestBody UpdateGlobalSettingsRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        log.info("Updating global development settings by user: {}", userId);

        GlobalDevelopmentAnalysisSettings updated = developmentSettingsUseCase.updateGlobalSettings(
                request.toCommand(userId));

        return ResponseEntity.ok(GlobalSettingsDto.from(updated));
    }

    /**
     * Resets global settings to factory defaults.
     */
    @PostMapping("/reset")
    public ResponseEntity<GlobalSettingsDto> resetToDefaults(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        log.info("Resetting global development settings to defaults by user: {}", userId);

        GlobalDevelopmentAnalysisSettings reset = developmentSettingsUseCase.resetToDefaults();
        return ResponseEntity.ok(GlobalSettingsDto.from(reset));
    }
}
