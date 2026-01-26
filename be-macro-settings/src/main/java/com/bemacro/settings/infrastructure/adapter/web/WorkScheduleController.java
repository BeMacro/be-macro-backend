package com.bemacro.settings.infrastructure.adapter.web;

import com.bemacro.settings.application.service.WorkScheduleService;
import com.bemacro.settings.domain.entity.WorkScheduleConfig;
import com.bemacro.settings.infrastructure.adapter.web.dto.WorkScheduleRequest;
import com.bemacro.settings.infrastructure.adapter.web.dto.WorkScheduleResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/settings/schedule")
@RequiredArgsConstructor
public class WorkScheduleController {

    private final WorkScheduleService workScheduleService;

    @GetMapping("/{contextName}")
    public ResponseEntity<WorkScheduleResponse> getWorkSchedule(@PathVariable String contextName) {
        log.info("GET /api/v1/settings/schedule/{}", contextName);
        return ResponseEntity.ok(WorkScheduleResponse.from(
                workScheduleService.getWorkSchedule(contextName)));
    }

    @PutMapping("/{contextName}")
    public ResponseEntity<WorkScheduleResponse> updateWorkSchedule(
            @PathVariable String contextName,
            @Valid @RequestBody WorkScheduleRequest request) {
        log.info("PUT /api/v1/settings/schedule/{}", contextName);

        WorkScheduleConfig newConfig = WorkScheduleConfig.builder()
                .timezone(request.getTimezone())
                .workDays(request.getWorkDays())
                .shiftStart(request.getShiftStart())
                .shiftEnd(request.getShiftEnd())
                .weekStartDay(request.getWeekStartDay())
                .allowOverride(request.isAllowOverride())
                .build();

        return ResponseEntity.ok(WorkScheduleResponse.from(
                workScheduleService.updateWorkSchedule(contextName, newConfig)));
    }
}
