package com.bemacro.datasource.application.service;

import com.bemacro.datasource.model.dto.response.TokenPolicyDto;
import com.bemacro.datasource.model.enums.SCMType;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Provides token policy (required scopes, token creation URL) per SCM type.
 * Single place to change permissions: edit this class when a scope or URL changes.
 */
@Service
public class IntegrationPolicyService {

    private final Map<SCMType, TokenPolicyDto> policies;

    public IntegrationPolicyService() {
        this.policies = buildPolicies();
    }

    /**
     * Returns token policies for all supported SCM types.
     * Key is SCM type name (e.g. "GITHUB") for JSON.
     */
    public Map<String, TokenPolicyDto> getPoliciesByScmType() {
        return policies.entrySet().stream()
                .collect(Collectors.toMap(e -> e.getKey().name(), Map.Entry::getValue));
    }

    public TokenPolicyDto getPolicy(SCMType scmType) {
        return policies.get(scmType);
    }

    private static Map<SCMType, TokenPolicyDto> buildPolicies() {
        Map<SCMType, TokenPolicyDto> map = new EnumMap<>(SCMType.class);

        // GitHub: repo (commits, PRs, repos), read:org (list orgs). Same path on GitHub Enterprise.
        map.put(SCMType.GITHUB, TokenPolicyDto.builder()
                .requiredScopes(List.of("repo", "read:org"))
                .tokenCreationUrl("https://github.com/settings/tokens/new")
                .tokenCreationPathSuffix("/settings/tokens/new")
                .scopeParam("scopes")
                .defaultDescription("BeMacro connection")
                .build());

        // GitLab: read_api (API), read_repository (repos/commits/MRs), read_user (user/group). Self-hosted: same path.
        map.put(SCMType.GITLAB, TokenPolicyDto.builder()
                .requiredScopes(List.of("read_api", "read_repository", "read_user"))
                .tokenCreationUrl("https://gitlab.com/-/profile/personal_access_tokens")
                .tokenCreationPathSuffix("/-/profile/personal_access_tokens")
                .scopeParam(null)
                .defaultDescription(null)
                .build());

        // Bitbucket Cloud: App passwords; Server uses different (HTTP tokens). Cloud URL only.
        map.put(SCMType.BITBUCKET, TokenPolicyDto.builder()
                .requiredScopes(List.of("Repository read"))
                .tokenCreationUrl("https://bitbucket.org/account/settings/app-passwords/")
                .tokenCreationPathSuffix(null)
                .scopeParam(null)
                .defaultDescription(null)
                .build());

        // Azure DevOps: Code (Read) for repos/commits/PRs. PAT created per org; self-hosted uses server URL.
        map.put(SCMType.AZURE_DEVOPS, TokenPolicyDto.builder()
                .requiredScopes(List.of("Code (Read)"))
                .tokenCreationUrl("https://learn.microsoft.com/en-us/azure/devops/organizations/accounts/use-personal-access-tokens-to-authenticate")
                .tokenCreationPathSuffix("/_usersSettings/tokens")
                .scopeParam(null)
                .defaultDescription(null)
                .build());

        // Jira: API token from atlassian.com account; not instance-specific.
        map.put(SCMType.JIRA, TokenPolicyDto.builder()
                .requiredScopes(List.of("API token"))
                .tokenCreationUrl("https://support.atlassian.com/atlassian-account/docs/manage-api-tokens/")
                .tokenCreationPathSuffix(null)
                .scopeParam(null)
                .defaultDescription(null)
                .build());

        return map;
    }
}
