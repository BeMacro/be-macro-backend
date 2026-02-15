package com.bemacro.specification.application.service.bottleneck;

import com.bemacro.specification.application.service.bottleneck.dto.SpecificationBottleneckType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Resolves i18n messages for specification bottleneck types.
 *
 * @author Ömer Karabaş
 */
@Component
@RequiredArgsConstructor
public class SpecificationBottleneckMessageResolver {

    private final MessageSource messageSource;

    /**
     * Gets the localized title for a bottleneck type.
     */
    public String getTitle(SpecificationBottleneckType type) {
        return getTitle(type, LocaleContextHolder.getLocale());
    }

    /**
     * Gets the localized title for a bottleneck type with specific locale.
     */
    public String getTitle(SpecificationBottleneckType type, Locale locale) {
        return getMessage(type.getTitleKey(), getDefaultTitle(type), locale);
    }

    /**
     * Gets the localized description for a bottleneck type.
     */
    public String getDescription(SpecificationBottleneckType type) {
        return getDescription(type, LocaleContextHolder.getLocale());
    }

    /**
     * Gets the localized description for a bottleneck type with specific locale.
     */
    public String getDescription(SpecificationBottleneckType type, Locale locale) {
        return getMessage(type.getDescriptionKey(), getDefaultDescription(type), locale);
    }

    /**
     * Gets the localized suggested action for a bottleneck type.
     */
    public String getSuggestedAction(SpecificationBottleneckType type, Locale locale) {
        String key = "spec.bottleneck." + type.name() + ".suggestedAction";
        return getMessage(key, getDefaultSuggestedAction(type), locale);
    }

    private String getMessage(String key, String defaultMessage, Locale locale) {
        try {
            Locale loc = locale != null ? locale : LocaleContextHolder.getLocale();
            return messageSource.getMessage(key, null, defaultMessage, loc);
        } catch (Exception e) {
            return defaultMessage;
        }
    }

    private String getDefaultTitle(SpecificationBottleneckType type) {
        return switch (type) {
            case ZOMBIE_ITEM -> "Zombie Item";
            case STALE_ITEM -> "Stale Item";
            case PING_PONG_ITEM -> "Ping Pong Item";
            case LONG_CYCLE_TIME -> "Long Cycle Time";
            case HIGH_WIP -> "High Work in Progress";
            case BLOCKED_RATIO -> "High Blocked Ratio";
            case HIGH_DEFECT_RATE -> "High Defect Rate";
            case UNASSIGNED_ITEM -> "Unassigned Item";
        };
    }

    private String getDefaultDescription(SpecificationBottleneckType type) {
        return switch (type) {
            case ZOMBIE_ITEM -> "This item has been stuck in the same state for too long";
            case STALE_ITEM -> "This item has not been updated recently";
            case PING_PONG_ITEM -> "This item has moved backwards in the workflow multiple times";
            case LONG_CYCLE_TIME -> "This item took too long to complete";
            case HIGH_WIP -> "Too many items are in progress at the same time";
            case BLOCKED_RATIO -> "A high percentage of items are blocked";
            case HIGH_DEFECT_RATE -> "The defect rate is higher than expected";
            case UNASSIGNED_ITEM -> "This item is in progress but has no assignee";
        };
    }

    private String getDefaultSuggestedAction(SpecificationBottleneckType type) {
        return switch (type) {
            case ZOMBIE_ITEM -> "Review this item and either move it forward, close it, or break it into smaller pieces";
            case STALE_ITEM -> "Check if this item is still relevant and update its status";
            case PING_PONG_ITEM -> "Review requirements clarity and definition of done";
            case LONG_CYCLE_TIME -> "Break down large items into smaller, manageable pieces";
            case HIGH_WIP -> "Limit work in progress and focus on completing existing items";
            case BLOCKED_RATIO -> "Address blockers to improve flow";
            case HIGH_DEFECT_RATE -> "Improve definition of done and quality practices";
            case UNASSIGNED_ITEM -> "Assign this item to a team member";
        };
    }
}
