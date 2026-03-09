package com.bemacro.integration.core.infrastructure.http;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.Base64;
import java.util.Map;

/**
 * Static factory methods for creating platform-specific HTTP headers.
 * Consolidates duplicated auth header creation from all handler classes.
 */
public final class HeaderFactories {

    private HeaderFactories() {
    }

    /** GitHub / Bitbucket OAuth — Bearer token. */
    public static HttpHeaders bearer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    /** GitLab — PRIVATE-TOKEN header. */
    public static HttpHeaders privateToken(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("PRIVATE-TOKEN", token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    /** Azure DevOps — Basic auth with :PAT (empty username, PAT as password). */
    public static HttpHeaders basicAuth(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String credentials = ":" + pat;
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes());
        headers.set("Authorization", "Basic " + encoded);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    /** Jenkins — Basic auth with username:apiToken. */
    public static HttpHeaders jenkinsAuth(String username, String apiToken) {
        HttpHeaders headers = new HttpHeaders();
        String credentials = username + ":" + apiToken;
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes());
        headers.set("Authorization", "Basic " + encoded);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    /**
     * Bitbucket App Password — Basic auth with workspace credentials.
     * Expects "username" and "appPassword" keys in the credentials map.
     */
    public static HttpHeaders bitbucketAppPassword(Map<String, String> credentials) {
        String username = credentials.get("username");
        String appPassword = credentials.get("appPassword");
        HttpHeaders headers = new HttpHeaders();
        String raw = username + ":" + appPassword;
        String encoded = Base64.getEncoder().encodeToString(raw.getBytes());
        headers.set("Authorization", "Basic " + encoded);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    /** Jira Cloud — Basic auth with email:apiToken (same as Azure pattern but with email). */
    public static HttpHeaders jiraAuth(String email, String apiToken) {
        HttpHeaders headers = new HttpHeaders();
        String credentials = email + ":" + apiToken;
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes());
        headers.set("Authorization", "Basic " + encoded);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
