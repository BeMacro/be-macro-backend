package com.bemacro.ai.infrastructure.adapter.persistence;

import com.bemacro.ai.domain.entity.AiOrganization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AiOrganizationJpaRepository extends JpaRepository<AiOrganization, UUID> {
    Optional<AiOrganization> findByDatasourceId(UUID datasourceId);
}
