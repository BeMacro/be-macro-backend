package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.GlobalDevelopmentAnalysisSettingsJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GlobalDevelopmentAnalysisSettingsJpaRepository extends JpaRepository<GlobalDevelopmentAnalysisSettingsJpaEntity, UUID> {
}
