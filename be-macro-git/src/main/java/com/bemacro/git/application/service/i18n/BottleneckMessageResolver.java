package com.bemacro.git.application.service.i18n;

import com.bemacro.git.application.service.bottleneck.dto.BottleneckType;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Service for resolving localized messages for bottleneck types.
 * Uses Spring's MessageSource for i18n support.
 */
@Service
public class BottleneckMessageResolver {

    private final MessageSource messageSource;

    public BottleneckMessageResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    /**
     * Get localized title for bottleneck type using current locale.
     */
    public String getTitle(BottleneckType type) {
        return getTitle(type, LocaleContextHolder.getLocale());
    }

    /**
     * Get localized title for bottleneck type using specified locale.
     */
    public String getTitle(BottleneckType type, Locale locale) {
        return messageSource.getMessage(type.getTitleKey(), null, type.name(), locale);
    }

    /**
     * Get localized description for bottleneck type using current locale.
     */
    public String getDescription(BottleneckType type) {
        return getDescription(type, LocaleContextHolder.getLocale());
    }

    /**
     * Get localized description for bottleneck type using specified locale.
     */
    public String getDescription(BottleneckType type, Locale locale) {
        return messageSource.getMessage(type.getDescriptionKey(), null, "", locale);
    }

    /**
     * Get both title and description as a localized message pair.
     */
    public LocalizedBottleneckInfo getInfo(BottleneckType type) {
        return getInfo(type, LocaleContextHolder.getLocale());
    }

    /**
     * Get both title and description as a localized message pair.
     */
    public LocalizedBottleneckInfo getInfo(BottleneckType type, Locale locale) {
        return new LocalizedBottleneckInfo(
                getTitle(type, locale),
                getDescription(type, locale)
        );
    }

    /**
     * Get localized suggested action for bottleneck type.
     * Message key: bottleneck.{type}.suggestedAction
     */
    public String getSuggestedAction(BottleneckType type, Locale locale) {
        String key = "bottleneck." + type.name() + ".suggestedAction";
        return messageSource.getMessage(key, null, "", locale);
    }

    /**
     * Record to hold localized bottleneck information.
     */
    public record LocalizedBottleneckInfo(String title, String description) {
    }
}
