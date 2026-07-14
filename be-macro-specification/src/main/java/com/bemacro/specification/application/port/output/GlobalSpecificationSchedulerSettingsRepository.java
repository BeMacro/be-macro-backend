package com.bemacro.specification.application.port.output;

import com.bemacro.specification.domain.entity.GlobalSpecificationSchedulerSettings;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GlobalSpecificationSchedulerSettingsRepository {

    List<GlobalSpecificationSchedulerSettings> findAll();

    GlobalSpecificationSchedulerSettings save(GlobalSpecificationSchedulerSettings settings);

    Optional<GlobalSpecificationSchedulerSettings> findById(UUID id);
}
