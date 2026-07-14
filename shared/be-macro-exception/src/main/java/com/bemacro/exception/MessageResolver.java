package com.bemacro.exception;

import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
@RequiredArgsConstructor
public class MessageResolver {

    private final MessageSource messageSource;

    public String resolve(String key, String defaultMessage, Locale locale) {
        try {
            Locale loc = locale != null ? locale : LocaleContextHolder.getLocale();
            return messageSource.getMessage(key, null, defaultMessage, loc);
        } catch (org.springframework.context.NoSuchMessageException e) {
            return defaultMessage;
        }
    }

    public String resolve(String key, String defaultMessage) {
        return resolve(key, defaultMessage, LocaleContextHolder.getLocale());
    }
}
