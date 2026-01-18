package com.bemacro.git.infrastructure.adapter.web;

import com.bemacro.git.application.port.input.GlobalSettingsUseCase;
import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import com.bemacro.git.infrastructure.adapter.web.dto.GlobalSettingsDto;
import com.bemacro.git.infrastructure.adapter.web.dto.UpdateGlobalSettingsRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for global analysis settings.
 * Admin-level settings management.
 *
 * @author Omer Karabas
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/settings/global")
@RequiredArgsConstructor
public class GlobalSettingsController {

    private final GlobalSettingsUseCase globalSettingsUseCase;

    /**
     * Gets current global settings.
     */
    @GetMapping
    public ResponseEntity<GlobalSettingsDto> getGlobalSettings() {
        log.debug("Getting global settings");

        GlobalAnalysisSettings settings = globalSettingsUseCase.getGlobalSettings();
        return ResponseEntity.ok(GlobalSettingsDto.from(settings));
    }

    /**
     * Updates global settings.
     * Only provided fields are updated, null fields are ignored.
     */
    @PutMapping
    public ResponseEntity<GlobalSettingsDto> updateGlobalSettings(
            @Valid @RequestBody UpdateGlobalSettingsRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        log.info("Updating global settings by user: {}", userId);

        GlobalAnalysisSettings updated = globalSettingsUseCase.updateGlobalSettings(
                request.toCommand(userId));

        return ResponseEntity.ok(GlobalSettingsDto.from(updated));
    }

    /**
     * Resets global settings to factory defaults.
     */
    @PostMapping("/reset")
    public ResponseEntity<GlobalSettingsDto> resetToDefaults(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {

        log.info("Resetting global settings to defaults by user: {}", userId);

        GlobalAnalysisSettings reset = globalSettingsUseCase.resetToDefaults();
        return ResponseEntity.ok(GlobalSettingsDto.from(reset));
    }
}
