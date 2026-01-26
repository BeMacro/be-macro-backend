package com.bemacro.settings.infrastructure.adapter.persistence.repository;

import com.bemacro.settings.domain.entity.TimezoneSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TimezoneSettingsJpaRepository extends JpaRepository<TimezoneSettings, UUID> {
    TimezoneSettings findTopByOrderByCreatedAtAsc();
}
