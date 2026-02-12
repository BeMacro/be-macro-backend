package com.bemacro.bottleneck.application.port.input;

import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;

import java.util.List;
import java.util.Locale;

/**
 * Port for providing bottleneck type definitions (title, description, category, suggested action).
 * Implementing modules (e.g. be-macro-git) supply the data; core only defines the contract and aggregates.
 */
public interface BottleneckDefinitionProvider {

    /**
     * Returns all bottleneck type definitions this module provides.
     * Titles and descriptions may be resolved for the given locale (e.g. via MessageSource).
     *
     * @param locale optional locale for i18n; may be null for default
     * @return list of definitions (never null)
     */
    List<BottleneckTypeDefinitionDto> getDefinitions(Locale locale);
}
