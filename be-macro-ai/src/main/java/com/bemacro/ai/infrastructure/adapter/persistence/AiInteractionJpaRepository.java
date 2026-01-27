package com.bemacro.ai.infrastructure.adapter.persistence;

import com.bemacro.ai.domain.entity.AiInteraction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AiInteractionJpaRepository extends JpaRepository<AiInteraction, UUID> {
    boolean existsByExternalId(String externalId);
}
