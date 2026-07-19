package com.bemacro.git.presentation.controller;

import com.bemacro.git.application.port.input.DevelopmentSettingsUseCase;
import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.git.presentation.mapper.GlobalDevelopmentSettingsMapper;
import com.bemacro.settings.model.dto.GlobalDevelopmentSettingsDto;
import com.bemacro.settings.model.dto.UpdateGlobalDevelopmentSettingsRequest;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.CurrentUser;
import com.bemacro.identity.model.security.CurrentUserProvider;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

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
    private final CurrentUserProvider currentUserProvider;

    /**
     * Gets current global development settings.
     */
    @GetMapping
    @RequirePermission("settings.global_development.view")
    public ApiResponse<GlobalDevelopmentSettingsDto> getGlobalSettings() {
        log.debug("Getting global development settings");

        GlobalDevelopmentAnalysisSettings settings = developmentSettingsUseCase.getGlobalSettings();
        return ApiResponse.success(mapper.toDto(settings));
    }

    /**
     * Updates global development settings.
     * Only provided fields are updated, null fields are ignored.
     */
    @PutMapping
    @RequirePermission("settings.global_development.manage")
    public ApiResponse<GlobalDevelopmentSettingsDto> updateGlobalSettings(
            @Valid @RequestBody UpdateGlobalDevelopmentSettingsRequest request) {

        String userId = resolveUserId();
        log.info("Updating global development settings by user: {}", userId);

        GlobalDevelopmentAnalysisSettings updated = developmentSettingsUseCase.updateGlobalSettings(
                request.toCommand(userId));

        return ApiResponse.success(mapper.toDto(updated));
    }

    /**
     * Resets global settings to factory defaults.
     */
    @PostMapping("/reset")
    @RequirePermission("settings.global_development.manage")
    public ApiResponse<GlobalDevelopmentSettingsDto> resetToDefaults() {

        String userId = resolveUserId();
        log.info("Resetting global development settings to defaults by user: {}", userId);

        GlobalDevelopmentAnalysisSettings reset = developmentSettingsUseCase.resetToDefaults();
        return ApiResponse.success(mapper.toDto(reset));
    }

    private String resolveUserId() {
        return currentUserProvider.getCurrentUser()
                .map(CurrentUser::getId)
                .map(UUID::toString)
                .orElse("system");
    }
}
