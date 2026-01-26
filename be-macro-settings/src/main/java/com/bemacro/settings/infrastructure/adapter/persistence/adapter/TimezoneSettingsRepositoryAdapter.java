package com.bemacro.settings.infrastructure.adapter.persistence.adapter;

import com.bemacro.settings.application.port.output.TimezoneSettingsRepository;
import com.bemacro.settings.domain.entity.TimezoneSettings;
import com.bemacro.settings.infrastructure.adapter.persistence.repository.TimezoneSettingsJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TimezoneSettingsRepositoryAdapter implements TimezoneSettingsRepository {

    private final TimezoneSettingsJpaRepository jpaRepository;

    @Override
    public Optional<TimezoneSettings> findFirst() {
        return Optional.ofNullable(jpaRepository.findTopByOrderByCreatedAtAsc());
    }

    @Override
    public TimezoneSettings save(TimezoneSettings settings) {
        return jpaRepository.save(settings);
    }
}
