package com.bemacro.bottleneck.application.service;

import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.port.input.BottleneckDefinitionProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Aggregates bottleneck type definitions from all implementing modules (e.g. git).
 * Core does not hold definition data; it only collects via BottleneckDefinitionProvider.
 */
@Service
@Slf4j
public class BottleneckDefinitionService {

    private final List<BottleneckDefinitionProvider> definitionProviders;

    @Autowired(required = false)
    public BottleneckDefinitionService(List<BottleneckDefinitionProvider> definitionProviders) {
        this.definitionProviders = definitionProviders != null ? definitionProviders : Collections.emptyList();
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
            for (BottleneckDefinitionProvider provider : definitionProviders) {
                try {
                    result.addAll(provider.getDefinitions(locale));
                } catch (Exception e) {
                    log.warn("BottleneckDefinitionProvider failed", e);
                }
            }
        }
        return result;
    }
}
