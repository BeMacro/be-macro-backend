package com.bemacro.bottleneck.application.port.input;

import com.bemacro.bottleneck.domain.definition.AtomicRuleDefinition;
import com.bemacro.bottleneck.domain.definition.CompositeRuleDefinition;

import java.util.List;

/**
 * Provides rule definitions. When a module implements this, it registers its static atomic/composite rules.
 * domain() is used internally for sync; API does not expose domain to callers.
 */
public interface RuleDefinitionProvider {

    /**
     * Scope for these rules (e.g. "GIT", "SPECIFICATION"). Default "default" if not overridden.
     */
    default String domain() {
        return "default";
    }

    default List<AtomicRuleDefinition> atomicRules() {
        return List.of();
    }

    default List<CompositeRuleDefinition> compositeRules() {
        return List.of();
    }
}
