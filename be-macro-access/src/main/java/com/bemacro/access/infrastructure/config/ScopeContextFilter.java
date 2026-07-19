package com.bemacro.access.infrastructure.config;

import com.bemacro.access.presentation.context.RequestScopeContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
@Order(100)
@RequiredArgsConstructor
public class ScopeContextFilter extends OncePerRequestFilter {

    private static final Pattern ORG_PATTERN = Pattern.compile(
        "/api/v1/organizations/([0-9a-fA-F-]+)");
    private static final Pattern TEAM_PATTERN = Pattern.compile(
        "/api/v1/teams/([0-9a-fA-F-]+)");
    private static final Pattern ORG_TEAM_PATTERN = Pattern.compile(
        "/api/v1/organizations/([0-9a-fA-F-]+)/teams/([0-9a-fA-F-]+)");
    private static final Pattern TEAMS_BY_ORG_PATTERN = Pattern.compile(
        "/api/v1/teams/organization/([0-9a-fA-F-]+)");

    private static final Map<String, String> MODULE_PREFIXES = Map.ofEntries(
        Map.entry("/api/v1/dora/", "dora"),
        Map.entry("/api/v1/development-analyses/", "git"),
        Map.entry("/api/v1/bottleneck/", "bottleneck"),
        Map.entry("/api/v1/specification-analyses/", "specification"),
        Map.entry("/api/v1/specification-discovery/", "specification"),
        Map.entry("/api/v1/specification/", "specification"),
        Map.entry("/api/v1/settings/", "settings"),
        Map.entry("/api/v1/datasources/", "datasource"),
        Map.entry("/api/v1/access/", "access"),
        Map.entry("/api/v1/authorization/", "authorization"),
        Map.entry("/api/v1/scm/", "scm"),
        Map.entry("/api/v1/users/", "user"),
        Map.entry("/api/v1/widget-exports/", "widget"),
        Map.entry("/api/v1/audit-logs/", "audit"));

    private final RequestScopeContext scopeContext;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();
        scopeContext.setRequestPath(path);

        var orgTeamMatcher = ORG_TEAM_PATTERN.matcher(path);
        if (orgTeamMatcher.find()) {
            scopeContext.setOrganizationId(parseUuid(orgTeamMatcher.group(1)));
            scopeContext.setTeamId(parseUuid(orgTeamMatcher.group(2)));
            scopeContext.setModuleType(resolveModuleType(path));
            filterChain.doFilter(request, response);
            return;
        }

        var teamsByOrgMatcher = TEAMS_BY_ORG_PATTERN.matcher(path);
        if (teamsByOrgMatcher.find()) {
            scopeContext.setOrganizationId(parseUuid(teamsByOrgMatcher.group(1)));
            scopeContext.setModuleType(resolveModuleType(path));
            filterChain.doFilter(request, response);
            return;
        }

        var teamMatcher = TEAM_PATTERN.matcher(path);
        if (teamMatcher.find()) {
            scopeContext.setTeamId(parseUuid(teamMatcher.group(1)));
            scopeContext.setModuleType(resolveModuleType(path));
            filterChain.doFilter(request, response);
            return;
        }

        var orgMatcher = ORG_PATTERN.matcher(path);
        if (orgMatcher.find()) {
            scopeContext.setOrganizationId(parseUuid(orgMatcher.group(1)));
        }

        scopeContext.setModuleType(resolveModuleType(path));
        filterChain.doFilter(request, response);
    }

    private String resolveModuleType(String path) {
        String lowerPath = path.toLowerCase();
        for (Map.Entry<String, String> entry : MODULE_PREFIXES.entrySet()) {
            if (lowerPath.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}