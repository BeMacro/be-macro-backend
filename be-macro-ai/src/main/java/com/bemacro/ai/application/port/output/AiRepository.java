package com.bemacro.ai.application.port.output;

import com.bemacro.ai.domain.entity.AiAccount;
import com.bemacro.ai.domain.entity.AiInteraction;
import com.bemacro.ai.domain.entity.AiOrganization;

import java.util.Optional;
import java.util.UUID;

public interface AiRepository {
    AiOrganization save(AiOrganization organization);
    AiAccount save(AiAccount account);
    AiInteraction save(AiInteraction interaction);

    Optional<AiOrganization> findOrganizationByDatasourceId(UUID datasourceId);
    Optional<AiAccount> findAccountByOrganizationIdAndExternalId(UUID organizationId, String externalId);
    Optional<AiAccount> findAccountByOrganizationIdAndEmail(UUID organizationId, String email);
    boolean existsInteractionByExternalId(String externalId);
}
