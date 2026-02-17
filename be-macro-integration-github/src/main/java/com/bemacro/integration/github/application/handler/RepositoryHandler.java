package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.github.domain.GitHubEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles repository listing for GitHub.
 */
@Slf4j
@Component("githubRepositoryHandler")
@RequiredArgsConstructor
public class RepositoryHandler {

    private static final int DEFAULT_PAGE_SIZE = 100;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Lists repositories for an organization or user.
     * Returns first 100 repositories sorted by last updated.
     */
    public List<RepositoryResponse> listRepositories(String token, String orgOrUsername, boolean isPersonal) {
        return listRepositories(token, orgOrUsername, isPersonal, 1, DEFAULT_PAGE_SIZE);
    }

    /**
     * Lists repositories with pagination support.
     */
    public List<RepositoryResponse> listRepositories(String token, String orgOrUsername, boolean isPersonal, int page,
            int perPage) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        String baseUrl;
        if (isPersonal) {
            baseUrl = GitHubEndpoint.USER_REPOS.toUrl(null).replace("{username}", orgOrUsername);
        } else {
            baseUrl = GitHubEndpoint.ORG_REPOS.toUrl(null).replace("{org}", orgOrUsername);
        }

        String url = baseUrl + "?per_page=" + perPage + "&sort=updated&page=" + page;

        try {
            String response = httpClient.get(url, headers);
            JsonNode reposArray = jsonParser.parse(response);

            if (reposArray.isArray()) {
                for (JsonNode repoNode : reposArray) {
                    repositories.add(parseRepository(repoNode));
                }
            }

            log.debug("Fetched {} repositories for {} (page {})", repositories.size(), orgOrUsername, page);
        } catch (Exception e) {
            log.error("Failed to fetch repositories for {}", orgOrUsername, e);
        }

        return repositories;
    }

    /**
     * Searches repositories within an organization using GitHub Search API.
     * Returns up to 100 matching repositories.
     */
    public List<RepositoryResponse> searchRepositories(String token, String orgOrUsername, String query) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        // Build search query: org:{org} {query} fork:true
        String searchQuery = "org:" + orgOrUsername;
        if (query != null && !query.isBlank()) {
            searchQuery += " " + query;
        }
        searchQuery += " fork:true";

        String encodedQuery = URLEncoder.encode(searchQuery, StandardCharsets.UTF_8);
        String url = GitHubEndpoint.SEARCH_REPOS.toUrl(null)
                + "?q=" + encodedQuery
                + "&sort=updated&order=desc&per_page=" + DEFAULT_PAGE_SIZE;

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode items = root.get("items");

            if (items != null && items.isArray()) {
                for (JsonNode repoNode : items) {
                    repositories.add(parseRepository(repoNode));
                }
            }

            log.debug("Search found {} repositories for org={} query={}", repositories.size(), orgOrUsername, query);
        } catch (Exception e) {
            log.error("Failed to search repositories for {} with query {}", orgOrUsername, query, e);
        }

        return repositories;
    }

    /**
     * Searches repositories for a user (personal account).
     */
    public List<RepositoryResponse> searchUserRepositories(String token, String username, String query) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        // Build search query: user:{username} {query} fork:true
        String searchQuery = "user:" + username;
        if (query != null && !query.isBlank()) {
            searchQuery += " " + query;
        }
        searchQuery += " fork:true";

        String encodedQuery = URLEncoder.encode(searchQuery, StandardCharsets.UTF_8);
        String url = GitHubEndpoint.SEARCH_REPOS.toUrl(null)
                + "?q=" + encodedQuery
                + "&sort=updated&order=desc&per_page=" + DEFAULT_PAGE_SIZE;

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode items = root.get("items");

            if (items != null && items.isArray()) {
                for (JsonNode repoNode : items) {
                    repositories.add(parseRepository(repoNode));
                }
            }

            log.debug("User search found {} repositories for user={} query={}", repositories.size(), username, query);
        } catch (Exception e) {
            log.error("Failed to search user repositories for {} with query {}", username, query, e);
        }

        return repositories;
    }

    private RepositoryResponse parseRepository(JsonNode repoNode) {
        return RepositoryResponse.builder()
                .id(String.valueOf(repoNode.get("id").asLong()))
                .name(repoNode.get("name").asText())
                .fullName(repoNode.get("full_name").asText())
                .description(jsonParser.getString(repoNode, "description"))
                .isPrivate(repoNode.get("private").asBoolean())
                .defaultBranch(jsonParser.getString(repoNode, "default_branch"))
                .cloneUrl(jsonParser.getString(repoNode, "clone_url"))
                .build();
    }

    /**
     * Lists all repositories accessible to the authenticated user.
     * Returns first 100 repositories sorted alphabetically by name.
     */
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        return listAccessibleRepositories(token, 1, DEFAULT_PAGE_SIZE);
    }

    /**
     * Lists ALL repositories accessible to the authenticated user.
     * Fetches all pages using GitHub's pagination.
     * @return Complete list of accessible repositories
     */
    public List<RepositoryResponse> listAllAccessibleRepositories(String token) {
        List<RepositoryResponse> allRepositories = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);
        
        String baseUrl = GitHubEndpoint.AUTHENTICATED_USER_REPOS.toUrl(null)
                + "?per_page=" + DEFAULT_PAGE_SIZE
                + "&sort=full_name"
                + "&direction=asc";

        int page = 1;
        int maxPages = 100; // Safety limit (10,000 repos max)

        try {
            while (page <= maxPages) {
                String url = baseUrl + "&page=" + page;
                String response = httpClient.get(url, headers);
                JsonNode reposArray = jsonParser.parse(response);

                if (!reposArray.isArray() || reposArray.isEmpty()) {
                    break;
                }

                int pageSize = 0;
                for (JsonNode repoNode : reposArray) {
                    allRepositories.add(parseRepository(repoNode));
                    pageSize++;
                }

                log.debug("Fetched page {} with {} accessible repositories", page, pageSize);

                if (pageSize < DEFAULT_PAGE_SIZE) {
                    break; // Last page
                }

                page++;
            }

            log.info("Total accessible repositories fetched: {}", allRepositories.size());
        } catch (Exception e) {
            log.error("Failed to fetch all accessible repositories at page {}", page, e);
        }

        return allRepositories;
    }

    /**
     * Lists all accessible repositories with pagination.
     * Uses /user/repos endpoint which returns all repos the user has access to.
     */
    public List<RepositoryResponse> listAccessibleRepositories(String token, int page, int perPage) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        // GitHub /user/repos returns repos where user is owner, collaborator, or org
        // member
        String url = GitHubEndpoint.AUTHENTICATED_USER_REPOS.toUrl(null)
                + "?per_page=" + perPage
                + "&sort=full_name" // Sort alphabetically
                + "&direction=asc"
                + "&page=" + page;

        try {
            String response = httpClient.get(url, headers);
            JsonNode reposArray = jsonParser.parse(response);

            if (reposArray.isArray()) {
                for (JsonNode repoNode : reposArray) {
                    repositories.add(parseRepository(repoNode));
                }
            }

            log.debug("Fetched {} accessible repositories (page {})", repositories.size(), page);
        } catch (Exception e) {
            log.error("Failed to fetch accessible repositories", e);
        }

        return repositories;
    }

    /**
     * Searches all accessible repositories.
     * Uses GitHub Search API with no org/user filter.
     */
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        if (query == null || query.isBlank()) {
            return listAccessibleRepositories(token);
        }

        // Search in all repos user has access to
        // Using "user:@me" would limit to owned repos, so we use a general search
        // and filter by accessible repos
        String searchQuery = query + " fork:true";
        String encodedQuery = URLEncoder.encode(searchQuery, StandardCharsets.UTF_8);
        String url = GitHubEndpoint.SEARCH_REPOS.toUrl(null)
                + "?q=" + encodedQuery
                + "&sort=updated&order=desc&per_page=" + DEFAULT_PAGE_SIZE;

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode items = root.get("items");

            if (items != null && items.isArray()) {
                for (JsonNode repoNode : items) {
                    repositories.add(parseRepository(repoNode));
                }
            }

            // Sort alphabetically by name
            repositories.sort(Comparator.comparing(RepositoryResponse::name, String.CASE_INSENSITIVE_ORDER));

            log.debug("Search found {} accessible repositories for query={}", repositories.size(), query);
        } catch (Exception e) {
            log.error("Failed to search accessible repositories with query {}", query, e);
        }

        return repositories;
    }

    /**
     * Verifies if the token has access to a repository specified by URL.
     * Parses the URL to extract owner/repo and checks access.
     */
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        // Parse GitHub URL to extract owner and repo
        // Supports: https://github.com/owner/repo, https://github.com/owner/repo.git
        Pattern pattern = Pattern.compile("github\\.com[/:]([^/]+)/([^/]+?)(?:\\.git)?/?$");
        Matcher matcher = pattern.matcher(repositoryUrl);

        if (!matcher.find()) {
            return RepositoryVerificationResponse.failure("Invalid GitHub repository URL format");
        }

        String owner = matcher.group(1);
        String repo = matcher.group(2);

        HttpHeaders headers = createHeaders(token);
        String url = GitHubEndpoint.REPO.toUrl(null)
                .replace("{owner}", owner)
                .replace("{repo}", repo);

        try {
            String response = httpClient.get(url, headers);
            JsonNode repoNode = jsonParser.parse(response);

            String fullName = repoNode.get("full_name").asText();
            String repoName = repoNode.get("name").asText();
            String defaultBranch = jsonParser.getString(repoNode, "default_branch");
            boolean isPrivate = repoNode.get("private").asBoolean();

            // Extract organization from full_name (owner/repo)
            String organization = fullName.contains("/") ? fullName.split("/")[0] : owner;

            log.info("Repository verified successfully: {}", fullName);
            return RepositoryVerificationResponse.success(
                    "GITHUB",
                    organization,
                    repoName,
                    fullName,
                    defaultBranch != null ? defaultBranch : "main",
                    isPrivate);
        } catch (Exception e) {
            log.error("Failed to verify repository: {} - {}", repositoryUrl, e.getMessage());
            return RepositoryVerificationResponse.failure(
                    "Repository not found or token lacks access: " + e.getMessage());
        }
    }

    private HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        return headers;
    }
}
