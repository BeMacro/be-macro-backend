package com.bemacro.ai.infrastructure.adapter.persistence;

import com.bemacro.ai.domain.entity.AiAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AiAccountJpaRepository extends JpaRepository<AiAccount, UUID> {
    Optional<AiAccount> findByOrganizationIdAndExternalId(UUID organizationId, String externalId);
    Optional<AiAccount> findByOrganizationIdAndEmail(UUID organizationId, String email);
}
