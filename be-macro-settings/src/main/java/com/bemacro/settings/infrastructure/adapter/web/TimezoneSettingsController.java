package com.bemacro.settings.infrastructure.adapter.web;

import com.bemacro.settings.application.service.TimezoneSettingsService;
import com.bemacro.settings.domain.entity.TimezoneSettings;
import com.bemacro.settings.infrastructure.adapter.web.dto.TimezoneSettingsDto;
import com.bemacro.settings.infrastructure.adapter.web.dto.UpdateTimezoneSettingsRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/settings/timezone")
@RequiredArgsConstructor
public class TimezoneSettingsController {

    private final TimezoneSettingsService service;

    @GetMapping
    public ResponseEntity<TimezoneSettingsDto> getTimezoneSettings() {
        log.info("GET /api/v1/settings/timezone");
        TimezoneSettings settings = service.getTimezoneSettings();
        return ResponseEntity.ok(TimezoneSettingsDto.from(settings));
    }

    @PutMapping
    public ResponseEntity<TimezoneSettingsDto> updateTimezoneSettings(
            @Valid @RequestBody UpdateTimezoneSettingsRequest request) {
        log.info("PUT /api/v1/settings/timezone");
        TimezoneSettings settings = service.updateTimezoneSettings(
                request.getTimezone(),
                request.getWorkingDays(),
                request.getWorkingHoursStart(),
                request.getWorkingHoursEnd());
        return ResponseEntity.ok(TimezoneSettingsDto.from(settings));
    }
}
