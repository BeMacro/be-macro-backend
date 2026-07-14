package com.bemacro.settings.application.port.output;

import com.bemacro.settings.domain.entity.WorkScheduleConfig;

import java.util.Optional;

public interface WorkScheduleConfigRepository {
    Optional<WorkScheduleConfig> findByContextName(String contextName);
    WorkScheduleConfig save(WorkScheduleConfig config);
}
