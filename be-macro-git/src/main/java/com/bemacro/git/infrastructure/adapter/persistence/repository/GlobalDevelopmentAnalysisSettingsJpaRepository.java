package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface GlobalDevelopmentAnalysisSettingsJpaRepository extends JpaRepository<GlobalDevelopmentAnalysisSettings, UUID> {
}
