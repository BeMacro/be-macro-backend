package com.bemacro.git.infrastructure.adapter.bottleneck;

import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.port.input.BottleneckDefinitionProvider;
import com.bemacro.git.application.service.bottleneck.dto.BottleneckType;
import com.bemacro.git.application.service.i18n.BottleneckMessageResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Git module's implementation of BottleneckDefinitionProvider.
 * Supplies definition data (title, description, category, suggested action) for all BottleneckTypes.
 * Contract is in bottleneck-core; data lives here.
 */
@Component
@RequiredArgsConstructor
public class GitBottleneckDefinitionProvider implements BottleneckDefinitionProvider {

    // Git-specific bottleneck categories (defined here, not in core)
    public static final String CATEGORY_PR_FLOW = "PR_FLOW";
    public static final String CATEGORY_REVIEW_QUALITY = "REVIEW_QUALITY";
    public static final String CATEGORY_COMMIT_QUALITY = "COMMIT_QUALITY";
    public static final String CATEGORY_WELLBEING = "WELLBEING";
    public static final String CATEGORY_KNOWLEDGE_RISK = "KNOWLEDGE_RISK";

    private final BottleneckMessageResolver messageResolver;

    @Override
    public List<BottleneckTypeDefinitionDto> getDefinitions(Locale locale) {
        Locale loc = locale != null ? locale : Locale.getDefault();
        return Arrays.stream(BottleneckType.values())
                .map(type -> toDefinition(type, loc))
                .collect(Collectors.toList());
    }

    private BottleneckTypeDefinitionDto toDefinition(BottleneckType type, Locale locale) {
        return BottleneckTypeDefinitionDto.builder()
                .typeCode(type.name())
                .baseType(type.isPrBottleneck() ? "PR" : "COMMIT")
                .category(toCategory(type))
                .title(messageResolver.getTitle(type, locale))
                .description(messageResolver.getDescription(type, locale))
                .suggestedAction(messageResolver.getSuggestedAction(type, locale))
                .subjectType(toSubjectType(type))
                .displayOrder(type.ordinal())
                .build();
    }

    private String toSubjectType(BottleneckType type) {
        // Most bottlenecks affect the same type as their base
        // Exception: HOT_FILES is commit-based but affects files
        return switch (type) {
            case HOT_FILES -> "FILE";
            default -> type.isPrBottleneck() ? "PR" : "COMMIT";
        };
    }

    private String toCategory(BottleneckType type) {
        return switch (type) {
            case SLOW_PICKUP, LONG_REVIEW, OVERSIZED_PR, PING_PONG, STALE_PR -> CATEGORY_PR_FLOW;
            case TOO_MANY_FILES, SELF_MERGE, NO_REVIEWER, HIGH_REWORK, REVIEWER_OVERLOAD, RUBBER_STAMP, SINGLE_REVIEWER, QUICK_MERGE, NO_CROSS_TEAM_REVIEW, UNRESOLVED_THREADS, SLOW_AUTHOR_RESPONSE -> CATEGORY_REVIEW_QUALITY;
            case HIGH_CHURN, LARGE_COMMITS, HOT_FILES, POOR_COMMIT_MSG, FIXUP_COMMITS -> CATEGORY_COMMIT_QUALITY;
            case AFTER_HOURS, WEEKEND_WORK, CONTINUOUS_WORK -> CATEGORY_WELLBEING;
            case KNOWLEDGE_ISLAND, LOW_OWNERSHIP, FORMER_CONTRIBUTOR -> CATEGORY_KNOWLEDGE_RISK;
        };
    }
}
