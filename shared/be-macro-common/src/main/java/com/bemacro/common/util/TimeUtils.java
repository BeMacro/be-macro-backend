package com.bemacro.common.util;

import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;

@Slf4j
public final class TimeUtils {

    private static final List<DateTimeFormatter> FORMATTERS = List.of(
            DateTimeFormatter.ISO_INSTANT,
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSS'Z'"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    );

    private TimeUtils() {
    }

    public static Instant parseInstant(String timestamp) {
        if (StringUtils.isBlank(timestamp)) {
            return null;
        }
        
        String trimmed = timestamp.trim();
        
        if (trimmed.endsWith("+00:00")) {
            trimmed = trimmed.replace("+00:00", "Z");
        }
        
        if (!trimmed.endsWith("Z") && !trimmed.contains("+") && !trimmed.contains("T")) {
            trimmed = trimmed + "T00:00:00Z";
        }
        
        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                return Instant.from(formatter.parse(trimmed));
            } catch (DateTimeParseException ignored) {
            }
        }
        
        try {
            return Instant.parse(trimmed);
        } catch (DateTimeParseException e) {
            log.warn("Failed to parse timestamp: {}", timestamp);
            return null;
        }
    }

    public static Instant parseInstantOrNow(String timestamp) {
        Instant parsed = parseInstant(timestamp);
        return Objects.nonNull(parsed) ? parsed : Instant.now();
    }

    public static Instant parseInstantOrDefault(String timestamp, Instant defaultValue) {
        Instant parsed = parseInstant(timestamp);
        return Objects.nonNull(parsed) ? parsed : defaultValue;
    }
}
