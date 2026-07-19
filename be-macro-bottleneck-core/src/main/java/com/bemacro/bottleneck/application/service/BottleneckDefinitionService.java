package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.port.input.BottleneckDefinitionProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Aggregates bottleneck type definitions from all implementing modules (e.g. git).
 * Core does not hold definition data; it only collects via BottleneckDefinitionProvider.
 */
@Service
@Slf4j
public class BottleneckDefinitionService {

    private final List<BottleneckDefinitionProvider> definitionProviders;

    public BottleneckDefinitionService(List<BottleneckDefinitionProvider> definitionProviders) {
        this.definitionProviders = definitionProviders;
    }

    /**
     * Returns all bottleneck type definitions from all registered providers.
     * If no provider is registered (e.g. core alone), returns an empty list.
     *
     * @param locale optional locale for i18n; may be null
     * @return combined list of definitions (never null)
     */
    public List<BottleneckTypeDefinitionDto> getAllDefinitions(Locale locale) {
        List<BottleneckTypeDefinitionDto> result = new ArrayList<>();
        if (definitionProviders != null) {
            AtomicInteger failedProviders = new AtomicInteger(0);
            for (BottleneckDefinitionProvider provider : definitionProviders) {
                try {
                    result.addAll(provider.getDefinitions(locale));
                } catch (RuntimeException e) {
                    failedProviders.incrementAndGet();
                    log.warn("BottleneckDefinitionProvider {} failed", provider.getClass().getSimpleName(), e);
                }
            }
            if (failedProviders.get() > 0) {
                log.error("BottleneckDefinitionService: {} of {} provider(s) failed (definitions may be missing)",
                        failedProviders.get(), definitionProviders.size());
            }
        }
        return result;
    }
}
