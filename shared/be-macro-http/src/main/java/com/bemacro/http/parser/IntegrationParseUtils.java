package com.bemacro.http.parser;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;

/**
 * Common parsing utilities shared across all integration modules.
 * Consolidates duplicated splitProject, parseTimestamp, etc. from handler classes.
 */
public final class IntegrationParseUtils {

    private IntegrationParseUtils() {
    }

    /**
     * Split a project string in "owner/repo" format into [owner, repo].
     *
     * @param project project identifier (e.g., "octocat/hello-world")
     * @return string array [owner, repo], or null if invalid format
     */
    public static String[] splitProject(String project) {
        if (Objects.isNull(project) || !project.contains("/")) {
            return null;
        }
        String[] parts = project.split("/", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return null;
        }
        return parts;
    }

    /**
     * Parse an ISO-8601 timestamp string to Instant.
     * Handles null/empty input gracefully.
     *
     * @param timestamp ISO-8601 timestamp (e.g., "2025-01-15T10:30:00Z")
     * @return parsed Instant, or null if input is null/empty/unparseable
     */
    public static Instant parseTimestamp(String timestamp) {
        if (StringUtils.isBlank(timestamp)) {
            return null;
        }
        try {
            return Instant.parse(timestamp);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * Parse a Unix epoch milliseconds value to Instant.
     *
     * @param epochMillis Unix timestamp in milliseconds
     * @return parsed Instant, or null if value is 0 or negative
     */
    public static Instant parseEpochMillis(long epochMillis) {
        if (epochMillis <= 0) {
            return null;
        }
        return Instant.ofEpochMilli(epochMillis);
    }

    /**
     * Normalize a base URL by removing trailing slashes and ensuring proper scheme.
     *
     * @param baseUrl the base URL to normalize
     * @return normalized URL, or null if input is null/blank
     */
    public static String normalizeBaseUrl(String baseUrl) {
        if (StringUtils.isBlank(baseUrl)) {
            return null;
        }
        String url = baseUrl.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        return url;
    }
}