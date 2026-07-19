package com.bemacro.settings.presentation.controller;

import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.settings.application.service.WorkScheduleService;
import com.bemacro.settings.domain.entity.WorkScheduleConfig;
import com.bemacro.settings.presentation.dto.WorkScheduleRequest;
import com.bemacro.settings.presentation.dto.WorkScheduleResponse;
import com.bemacro.common.model.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/settings/schedule")
@RequiredArgsConstructor
public class WorkScheduleController {

    private final WorkScheduleService workScheduleService;

    @GetMapping("/{contextName}")
    @RequirePermission("settings.work_schedule.view")
    public ApiResponse<WorkScheduleResponse> getWorkSchedule(@PathVariable String contextName) {
        log.info("GET /api/v1/settings/schedule/{}", contextName);
        return ApiResponse.success(WorkScheduleResponse.from(
                workScheduleService.getWorkSchedule(contextName)));
    }

    @PutMapping("/{contextName}")
    @RequirePermission("settings.work_schedule.manage")
    public ApiResponse<WorkScheduleResponse> updateWorkSchedule(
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

        return ApiResponse.success(WorkScheduleResponse.from(
                workScheduleService.updateWorkSchedule(contextName, newConfig)));
    }
}
