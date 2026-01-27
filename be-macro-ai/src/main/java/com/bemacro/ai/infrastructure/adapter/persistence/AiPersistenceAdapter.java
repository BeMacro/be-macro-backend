package com.bemacro.ai.infrastructure.adapter.persistence;

import com.bemacro.ai.application.port.output.AiRepository;
import com.bemacro.ai.domain.entity.AiAccount;
import com.bemacro.ai.domain.entity.AiInteraction;
import com.bemacro.ai.domain.entity.AiOrganization;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AiPersistenceAdapter implements AiRepository {

    private final AiOrganizationJpaRepository organizationRepository;
    private final AiAccountJpaRepository accountRepository;
    private final AiInteractionJpaRepository interactionRepository;

    @Override
    public AiOrganization save(AiOrganization organization) {
        return organizationRepository.save(organization);
    }

    @Override
    public AiAccount save(AiAccount account) {
        return accountRepository.save(account);
    }

    @Override
    public AiInteraction save(AiInteraction interaction) {
        return interactionRepository.save(interaction);
    }

    @Override
    public Optional<AiOrganization> findOrganizationByDatasourceId(UUID datasourceId) {
        return organizationRepository.findByDatasourceId(datasourceId);
    }

    @Override
    public Optional<AiAccount> findAccountByOrganizationIdAndExternalId(UUID organizationId, String externalId) {
        return accountRepository.findByOrganizationIdAndExternalId(organizationId, externalId);
    }

    @Override
    public Optional<AiAccount> findAccountByOrganizationIdAndEmail(UUID organizationId, String email) {
        return accountRepository.findByOrganizationIdAndEmail(organizationId, email);
    }

    @Override
    public boolean existsInteractionByExternalId(String externalId) {
        return interactionRepository.existsByExternalId(externalId);
    }
}
