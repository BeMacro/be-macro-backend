package com.bemacro.bottleneck.infrastructure.config;

import com.bemacro.bottleneck.application.service.RuleDefinitionSyncService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;

/**
 * Bootstraps rule definitions on application startup.
 */
@Configuration
@RequiredArgsConstructor
public class RuleDefinitionBootstrapConfig {

    private final RuleDefinitionSyncService syncService;

    @PostConstruct
    public void bootstrap() {
        syncService.syncAll();
    }
}
