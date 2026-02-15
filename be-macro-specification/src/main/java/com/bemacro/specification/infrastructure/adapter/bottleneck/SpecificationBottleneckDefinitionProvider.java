package com.bemacro.specification.infrastructure.adapter.bottleneck;

import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.port.input.BottleneckDefinitionProvider;
import com.bemacro.specification.application.service.bottleneck.SpecificationBottleneckMessageResolver;
import com.bemacro.specification.application.service.bottleneck.dto.SpecificationBottleneckType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Specification module's implementation of BottleneckDefinitionProvider.
 * Supplies definition data (title, description, category, suggested action) for all SpecificationBottleneckTypes.
 * Contract is in bottleneck-core; data lives here.
 *
 * @author Ömer Karabaş
 */
@Component
@RequiredArgsConstructor
public class SpecificationBottleneckDefinitionProvider implements BottleneckDefinitionProvider {

    // Specification-specific bottleneck categories (defined here, not in core)
    public static final String CATEGORY_SPEC_ITEM_FLOW = "SPEC_ITEM_FLOW";
    public static final String CATEGORY_SPEC_WORKLOAD = "SPEC_WORKLOAD";
    public static final String CATEGORY_SPEC_QUALITY = "SPEC_QUALITY";

    private final SpecificationBottleneckMessageResolver messageResolver;

    @Override
    public List<BottleneckTypeDefinitionDto> getDefinitions(Locale locale) {
        Locale loc = locale != null ? locale : Locale.getDefault();
        return Arrays.stream(SpecificationBottleneckType.values())
                .map(type -> toDefinition(type, loc))
                .collect(Collectors.toList());
    }

    private BottleneckTypeDefinitionDto toDefinition(SpecificationBottleneckType type, Locale locale) {
        return BottleneckTypeDefinitionDto.builder()
                .typeCode(type.name())
                .category(toCategory(type))
                .title(messageResolver.getTitle(type, locale))
                .description(messageResolver.getDescription(type, locale))
                .suggestedAction(messageResolver.getSuggestedAction(type, locale))
                .subjectType("SPEC_ITEM")
                .displayOrder(type.ordinal())
                .build();
    }

    private String toCategory(SpecificationBottleneckType type) {
        return switch (type) {
            case ZOMBIE_ITEM, STALE_ITEM, LONG_CYCLE_TIME -> CATEGORY_SPEC_ITEM_FLOW;
            case HIGH_WIP, BLOCKED_RATIO, UNASSIGNED_ITEM -> CATEGORY_SPEC_WORKLOAD;
            case PING_PONG_ITEM, HIGH_DEFECT_RATE -> CATEGORY_SPEC_QUALITY;
        };
    }
}
