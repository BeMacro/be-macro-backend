package com.bemacro.ai.application.service;

import com.bemacro.ai.application.port.output.AiDatasourcePort;
import com.bemacro.ai.application.port.output.AiIntegrationPort;
import com.bemacro.ai.application.port.output.AiRepository;
import com.bemacro.ai.domain.entity.AiAccount;
import com.bemacro.ai.domain.entity.AiInteraction;
import com.bemacro.ai.domain.entity.AiOrganization;
import com.bemacro.datasource.model.enums.IntegrationType;
import com.bemacro.ai.model.AiInteractionResponse;
import com.bemacro.ai.model.AiUserResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AiAnalysisService {

    private final AiDatasourcePort datasourcePort;
    private final AiIntegrationPort integrationPort;
    private final AiRepository aiRepository;

    @Transactional
    public void collectData(UUID datasourceId) {
        log.info("Starting AI data collection for datasource: {}", datasourceId);

        // No need to fetch token here, integration service fetches it.
        IntegrationType type = datasourcePort.getIntegrationType(datasourceId);

        // Fetch last 30 days or based on last sync (omitted for MVP, fetching last 24h)
        Instant since = Instant.now().minusSeconds(86400);
        Instant until = Instant.now();

        List<AiInteractionResponse> interactions = integrationPort.fetchInteractions(
                datasourceId, type, since, until);

        log.info("Fetched {} interactions", interactions.size());

        // Ensure Organization exists
        AiOrganization organization = aiRepository.findOrganizationByDatasourceId(datasourceId)
                .orElseGet(() -> {
                    AiOrganization org = new AiOrganization();
                    org.setDatasourceId(datasourceId);
                    org.setName("Organization for " + datasourceId); // Should fetch real name if possible
                    return aiRepository.save(org);
                });

        for (AiInteractionResponse resp : interactions) {
            processInteraction(resp, organization);
        }
    }

    private void processInteraction(AiInteractionResponse resp, AiOrganization organization) {
        if (resp.externalId() != null && aiRepository.existsInteractionByExternalId(resp.externalId())) {
            log.debug("Interaction {} already exists, skipping", resp.externalId());
            return;
        }

        // Ensure Account
        AiUserResponse userResp = resp.user();
        AiAccount account = null;

        if (userResp.id() != null) {
            Optional<AiAccount> opt = aiRepository.findAccountByOrganizationIdAndExternalId(organization.getId(), userResp.id());
            if (opt.isPresent()) account = opt.get();
        }

        if (account == null && userResp.email() != null) {
             Optional<AiAccount> opt = aiRepository.findAccountByOrganizationIdAndEmail(organization.getId(), userResp.email());
             if (opt.isPresent()) account = opt.get();
        }

        if (account == null) {
            account = new AiAccount();
            account.setOrganization(organization);
            account.setExternalId(userResp.id());
            account.setEmail(userResp.email() != null ? userResp.email() : "unknown-" + UUID.randomUUID() + "@example.com");
            account.setName(userResp.name());
            account = aiRepository.save(account);
        }

        // Save Interaction
        AiInteraction interaction = new AiInteraction();
        interaction.setAccount(account);
        interaction.setExternalId(resp.externalId());
        interaction.setTimestamp(resp.timestamp());
        interaction.setModel(resp.model());
        interaction.setInteractionType(resp.type());
        interaction.setDurationMs(resp.durationMs());
        interaction.setConversationId(resp.conversationId());
        interaction.setProvider(organization.getName().contains("Google") ? "GOOGLE" : "UNKNOWN"); // TODO: Pass provider properly
        interaction.setRawData(resp.rawData());
        interaction.setMetadata(resp.providerSpecificMetadata());

        if (resp.usage() != null) {
            interaction.setPromptTokens(resp.usage().promptTokens());
            interaction.setCompletionTokens(resp.usage().completionTokens());
            interaction.setTotalTokens(resp.usage().totalTokens());
        }

        aiRepository.save(interaction);
    }
}
