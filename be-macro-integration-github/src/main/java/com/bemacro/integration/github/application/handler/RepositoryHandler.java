package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.PullRequestState;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.model.ReviewState;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.github.domain.GitHubEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.StreamSupport;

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

    /**
     * Lists ALL commits for a repository within a date range.
     * Fetches all pages using GitHub's pagination.
     */
    /**
     * Lists ALL commits for a repository within a date range from ALL branches.
     * Fetches all pages using GitHub's pagination.
     */
    public List<CommitResponse> listCommits(String token, String owner, String repo,
            Instant since, Instant until) {
        // Use a Map to deduplicate commits by SHA
        java.util.Map<String, CommitResponse> uniqueCommits = new java.util.HashMap<>();

        // 1. Fetch all branches
        List<String> branches = listBranches(token, owner, repo);
        log.info("Found {} branches for {}/{}", branches.size(), owner, repo);

        if (branches.isEmpty()) {
            // Fallback to default branch if no branches found (shouldn't happen usually)
            branches.add("HEAD");
        }

        // 2. Fetch commits for each branch
        for (String branch : branches) {
            log.debug("Fetching commits for branch: {}", branch);
            fetchCommitsForBranch(token, owner, repo, branch, since, until, uniqueCommits);
        }

        log.info("Total unique commits fetched for {}/{}: {}", owner, repo, uniqueCommits.size());
        return new ArrayList<>(uniqueCommits.values());
    }

    private void fetchCommitsForBranch(String token, String owner, String repo, String branchSha,
            Instant since, Instant until, java.util.Map<String, CommitResponse> uniqueCommits) {
        HttpHeaders headers = createHeaders(token);
        String baseUrl = GitHubEndpoint.REPO.toUrl(null)
                .replace("{owner}", owner)
                .replace("{repo}", repo) + "/commits?per_page=" + DEFAULT_PAGE_SIZE + "&sha="
                + URLEncoder.encode(branchSha, StandardCharsets.UTF_8);

        if (since != null) {
            baseUrl += "&since=" + since.toString();
        }
        if (until != null) {
            baseUrl += "&until=" + until.toString();
        }

        int page = 1;
        int maxPages = 200; // Increased limit

        try {
            while (page <= maxPages) {
                String url = baseUrl + "&page=" + page;
                String response = httpClient.get(url, headers);
                JsonNode commitsArray = jsonParser.parse(response);

                if (!commitsArray.isArray() || commitsArray.isEmpty()) {
                    break;
                }

                int pageSize = 0;

                for (JsonNode commitNode : commitsArray) {
                    String sha = commitNode.get("sha").asText();

                    // Optimization: If we already have this commit, we might have processed this
                    // history
                    // BUT: Different branches might merge into same history.
                    // To be safe, we process, but skip adding if exists.
                    // Ideally, we could stop if we see a commit we fully processed, but DAGs are
                    // complex.
                    // For now, simple deduplication.
                    if (!uniqueCommits.containsKey(sha)) {
                        uniqueCommits.put(sha, parseCommit(commitNode));

                    }
                    pageSize++;
                }

                // logging reduced to avoid noise
                // log.debug("Fetched page {} for branch {} with {} items", page, branchSha,
                // pageSize);

                if (pageSize < DEFAULT_PAGE_SIZE) {
                    break;
                }

                // If massive repo, optimization: stop if entire page was already known?
                // Risky if history diverges and converges. Keeping it simple for now.

                page++;
            }
        } catch (Exception e) {
            log.error("Failed to fetch commits for {}/{} branch {} at page {}", owner, repo, branchSha, page, e);
        }
    }

    /**
     * Lists all branches for a repository.
     */
    public List<String> listBranches(String token, String owner, String repo) {
        List<String> branches = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);
        String baseUrl = GitHubEndpoint.REPO.toUrl(null)
                .replace("{owner}", owner)
                .replace("{repo}", repo) + "/branches?per_page=" + DEFAULT_PAGE_SIZE;

        int page = 1;
        int maxPages = 50;

        try {
            while (page <= maxPages) {
                String url = baseUrl + "&page=" + page;
                String response = httpClient.get(url, headers);
                JsonNode branchesArray = jsonParser.parse(response);

                if (!branchesArray.isArray() || branchesArray.isEmpty()) {
                    break;
                }

                int pageSize = 0;
                for (JsonNode branchNode : branchesArray) {
                    branches.add(branchNode.get("name").asText());
                    pageSize++;
                }

                if (pageSize < DEFAULT_PAGE_SIZE) {
                    break;
                }
                page++;
            }
        } catch (Exception e) {
            log.error("Failed to fetch branches for {}/{}", owner, repo, e);
        }
        return branches;
    }

    /**
     * Lists ALL pull requests for a repository.
     * Fetches all pages using GitHub's pagination.
     */
    public List<PullRequestResponse> listPullRequests(String token, String owner, String repo, String state) {
        List<PullRequestResponse> allPullRequests = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        String prState = state != null ? state : "all";
        String baseUrl = GitHubEndpoint.REPO.toUrl(null)
                .replace("{owner}", owner)
                .replace("{repo}", repo) + "/pulls?state=" + prState + "&per_page=" + DEFAULT_PAGE_SIZE;

        int page = 1;
        int maxPages = 100; // Safety limit

        try {
            while (page <= maxPages) {
                String url = baseUrl + "&page=" + page;
                String response = httpClient.get(url, headers);
                JsonNode prsArray = jsonParser.parse(response);

                if (!prsArray.isArray() || prsArray.isEmpty()) {
                    break; // No more PRs
                }

                int pageSize = 0;
                for (JsonNode prNode : prsArray) {
                    allPullRequests.add(parsePullRequest(prNode, token, owner, repo));
                    pageSize++;
                }

                log.debug("Fetched page {} with {} PRs for {}/{}", page, pageSize, owner, repo);

                // If we got less than per_page, we're on the last page
                if (pageSize < DEFAULT_PAGE_SIZE) {
                    break;
                }

                page++;
            }

            log.info("Total pull requests fetched for {}/{}: {}", owner, repo, allPullRequests.size());
        } catch (Exception e) {
            log.error("Failed to fetch pull requests for {}/{} at page {}", owner, repo, page, e);
        }

        return allPullRequests;
    }

    private CommitResponse parseCommit(JsonNode commitNode) {
        JsonNode commit = commitNode.get("commit");
        JsonNode author = commit.get("author");
        JsonNode committer = commit.get("committer");
        JsonNode ghAuthor = commitNode.get("author");

        List<String> parentShas = new ArrayList<>();
        JsonNode parents = commitNode.get("parents");
        if (parents != null && parents.isArray()) {
            for (JsonNode parent : parents) {
                parentShas.add(parent.get("sha").asText());
            }
        }

        return CommitResponse.builder()
                .sha(commitNode.get("sha").asText())
                .message(commit.get("message").asText())
                .authorName(author != null ? jsonParser.getString(author, "name") : null)
                .authorEmail(author != null ? jsonParser.getString(author, "email") : null)
                .authorUsername(ghAuthor != null ? jsonParser.getString(ghAuthor, "login") : null)
                .committerName(committer != null ? jsonParser.getString(committer, "name") : null)
                .committerEmail(committer != null ? jsonParser.getString(committer, "email") : null)
                .authorDate(author != null ? parseInstant(jsonParser.getString(author, "date")) : null)
                .committerDate(committer != null ? parseInstant(jsonParser.getString(committer, "date")) : null)
                .parentShas(parentShas)
                .webUrl(jsonParser.getString(commitNode, "html_url"))
                .additions(0) // Would need separate API call for stats
                .deletions(0)
                .filesChanged(0)
                .build();
    }

    private PullRequestResponse parsePullRequest(JsonNode prNode, String token, String owner, String repo) {
        JsonNode user = prNode.get("user");
        JsonNode head = prNode.get("head");
        JsonNode base = prNode.get("base");

        // Parse state
        String stateStr = jsonParser.getString(prNode, "state");
        boolean merged = prNode.has("merged_at") && !prNode.get("merged_at").isNull();
        PullRequestState prState = merged ? PullRequestState.MERGED
                : "open".equals(stateStr) ? PullRequestState.OPEN : PullRequestState.CLOSED;

        // Fetch reviews for this PR
        List<PullRequestResponse.ReviewResponse> reviews = fetchReviews(token, owner, repo,
                prNode.get("number").asInt());

        return PullRequestResponse.builder()
                .externalId(String.valueOf(prNode.get("id").asLong()))
                .number(prNode.get("number").asInt())
                .title(jsonParser.getString(prNode, "title"))
                .description(jsonParser.getString(prNode, "body"))
                .authorName(user != null ? jsonParser.getString(user, "login") : null)
                .authorEmail(null) // GitHub doesn't expose email in PR
                .authorUsername(user != null ? jsonParser.getString(user, "login") : null)
                .sourceBranch(head != null ? jsonParser.getString(head, "ref") : null)
                .targetBranch(base != null ? jsonParser.getString(base, "ref") : null)
                .state(prState)
                .isDraft(prNode.has("draft") && prNode.get("draft").asBoolean())
                .createdAt(parseInstant(jsonParser.getString(prNode, "created_at")))
                .updatedAt(parseInstant(jsonParser.getString(prNode, "updated_at")))
                .mergedAt(parseInstant(jsonParser.getString(prNode, "merged_at")))
                .closedAt(parseInstant(jsonParser.getString(prNode, "closed_at")))
                .mergedBy(null) // Would need to fetch merge details
                .mergeCommitSha(jsonParser.getString(prNode, "merge_commit_sha"))
                .webUrl(jsonParser.getString(prNode, "html_url"))
                .additions(prNode.has("additions") ? prNode.get("additions").asInt() : 0)
                .deletions(prNode.has("deletions") ? prNode.get("deletions").asInt() : 0)
                .filesChanged(prNode.has("changed_files") ? prNode.get("changed_files").asInt() : 0)
                .commitsCount(prNode.has("commits") ? prNode.get("commits").asInt() : 0)
                .commentsCount(prNode.has("comments") ? prNode.get("comments").asInt() : 0)
                .reviewCommentsCount(prNode.has("review_comments") ? prNode.get("review_comments").asInt() : 0)
                .commitShas(new ArrayList<>()) // Would need separate API call
                .reviews(reviews)
                .build();
    }

    private List<PullRequestResponse.ReviewResponse> fetchReviews(String token, String owner,
            String repo, int prNumber) {
        List<PullRequestResponse.ReviewResponse> reviews = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        String url = GitHubEndpoint.REPO.toUrl(null)
                .replace("{owner}", owner)
                .replace("{repo}", repo) + "/pulls/" + prNumber + "/reviews";

        try {
            String response = httpClient.get(url, headers);
            JsonNode reviewsArray = jsonParser.parse(response);

            if (reviewsArray.isArray()) {
                for (JsonNode reviewNode : reviewsArray) {
                    JsonNode user = reviewNode.get("user");
                    String stateStr = jsonParser.getString(reviewNode, "state");

                    ReviewState reviewState = switch (stateStr != null ? stateStr.toUpperCase() : "") {
                        case "APPROVED" -> ReviewState.APPROVED;
                        case "CHANGES_REQUESTED" -> ReviewState.CHANGES_REQUESTED;
                        case "COMMENTED" -> ReviewState.COMMENTED;
                        case "DISMISSED" -> ReviewState.DISMISSED;
                        default -> ReviewState.PENDING;
                    };

                    reviews.add(PullRequestResponse.ReviewResponse.builder()
                            .reviewerName(user != null ? jsonParser.getString(user, "login") : null)
                            .reviewerEmail(null)
                            .reviewerUsername(user != null ? jsonParser.getString(user, "login") : null)
                            .state(reviewState)
                            .submittedAt(parseInstant(jsonParser.getString(reviewNode, "submitted_at")))
                            .body(jsonParser.getString(reviewNode, "body"))
                            .build());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch reviews for PR #{} in {}/{}", prNumber, owner, repo, e);
        }

        return reviews;
    }

    private Instant parseInstant(String dateStr) {
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(dateStr);
        } catch (Exception e) {
            log.debug("Failed to parse date: {}", dateStr);
            return null;
        }
    }
}
