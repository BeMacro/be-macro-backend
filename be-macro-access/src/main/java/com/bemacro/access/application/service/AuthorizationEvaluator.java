package com.bemacro.access.application.service;

import com.bemacro.access.application.port.output.AccessRoleAssignmentRepository;
import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.application.port.output.OrganizationQueryPort;
import com.bemacro.access.domain.entity.AuthorizationDecision;
import com.bemacro.access.domain.entity.Capability;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.domain.entity.RoleAssignment;
import com.bemacro.access.domain.enums.RoleStatus;
import com.bemacro.access.domain.valueobject.CapabilityKey;
import com.bemacro.access.domain.valueobject.ModuleScope;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import com.bemacro.identity.model.security.TeamVisibilityPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AuthorizationEvaluator implements TeamVisibilityPort {

    private final AccessRoleAssignmentRepository assignmentRepository;
    private final AccessRoleRepository roleRepository;
    private final AccessCapabilityRepository capabilityRepository;
    private final OrganizationQueryPort organizationQueryPort;
    private final CompositeRuleEvaluator compositeRuleEvaluator;

    private static final String SCOPE_GLOBAL = "GLOBAL";
    private static final String SCOPE_ORGANIZATION = "ORGANIZATION";
    private static final String SCOPE_TEAM = "TEAM";
    private static final String PRINCIPAL_USER = "USER";
    private static final String PRINCIPAL_TEAM = "TEAM";

    public AuthorizationDecision evaluate(String capabilityKey, UUID userId, UUID organizationId, UUID teamId, String moduleType) {
        Integer targetTeamDepth = Objects.nonNull(teamId) ? organizationQueryPort.findTeamDepthLevel(teamId) : null;
        Map<String, Object> ruleContext = buildRuleContext(userId, organizationId, teamId, targetTeamDepth, moduleType);

        // Global composite rules first (deny override)
        Optional<AuthorizationDecision> compositeDeny = compositeRuleEvaluator.evaluateDenyOverride(
                capabilityKey, organizationId, ruleContext);
        if (compositeDeny.isPresent() && !compositeDeny.get().isAllowed()) {
            return compositeDeny.get();
        }

        List<RoleAssignment> userAssignments = assignmentRepository.findByPrincipal(PRINCIPAL_USER, userId);

        List<UUID> userTeamIds = userAssignments.stream()
            .filter(a -> SCOPE_TEAM.equals(a.getScopeType()))
            .map(RoleAssignment::getScopeId)
            .filter(Objects::nonNull)
            .collect(Collectors.toList());

        List<RoleAssignment> teamAssignments = new ArrayList<>();
        for (UUID teamId_ : userTeamIds) {
            teamAssignments.addAll(assignmentRepository.findByPrincipal(PRINCIPAL_TEAM, teamId_));
        }

        List<RoleAssignment> allAssignments = new ArrayList<>(userAssignments);
        allAssignments.addAll(teamAssignments);

        // Batch-load roles and their capability ids up front to avoid per-assignment round-trips.
        Set<UUID> roleIds = allAssignments.stream()
            .map(RoleAssignment::getRoleId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<UUID, Role> rolesById = roleRepository.findByIdIn(roleIds).stream()
            .collect(Collectors.toMap(Role::getId, r -> r, (a, b) -> a));
        Map<UUID, List<UUID>> capabilityIdsByRoleId = roleRepository.findCapabilityIdsByRoleIds(roleIds);
        // Resolve the requested capability key once instead of once per role assignment.
        UUID targetCapabilityId = capabilityRepository.findByKey(capabilityKey)
            .map(Capability::getId)
            .orElse(null);

        String matchedRoleName = null;
        String matchedScope = null;
        UUID inheritedFromTeamId = null;

        for (RoleAssignment assignment : allAssignments) {
            Role role = rolesById.get(assignment.getRoleId());
            if (Objects.isNull(role)) continue;

            if (role.getStatus() != RoleStatus.ACTIVE) continue;

            List<UUID> capIds = capabilityIdsByRoleId.getOrDefault(role.getId(), Collections.emptyList());
            boolean hasCapability = Objects.nonNull(targetCapabilityId) && capIds.contains(targetCapabilityId);

            if (!hasCapability) continue;

            // Module scope check — if role has moduleScopes, capability must be in one of them
            if (CollectionUtils.isNotEmpty(role.getModuleScopes())) {
                CapabilityKey ck = CapabilityKey.fromKey(capabilityKey);
                // If no moduleType provided, fall back to capability's own module scope
                ModuleScope requiredModuleScope = (StringUtils.isNotBlank(moduleType))
                        ? ModuleScope.fromModuleType(moduleType)
                        : (Objects.nonNull(ck) ? ck.getModuleScope() : null);
                
                if (Objects.nonNull(requiredModuleScope) && !role.getModuleScopes().contains(requiredModuleScope)) {
                    continue;
                }
            }

            // Hierarchy depth-level check
            if (Objects.nonNull(targetTeamDepth) && !isDepthInRoleScope(targetTeamDepth, role)) {
                continue;
            }

            // Role's condition tree check
            if (StringUtils.isNotBlank(role.getConditionTree())) {
                if (!compositeRuleEvaluator.evaluateRoleCondition(role.getConditionTree(), ruleContext)) {
                    continue;
                }
            }

            boolean match = false;
            switch (assignment.getScopeType()) {
                case SCOPE_GLOBAL -> match = true;
                case SCOPE_ORGANIZATION -> match = Objects.nonNull(organizationId) && organizationId.equals(assignment.getScopeId());
                case SCOPE_TEAM -> {
                    if (Objects.nonNull(teamId) && teamId.equals(assignment.getScopeId())) {
                        match = true;
                        matchedScope = "DIRECT_TEAM";
                    } else if (Objects.nonNull(teamId)) {
                        Set<UUID> ancestors = organizationQueryPort.findAncestorTeamIds(teamId);
                        if (ancestors.contains(assignment.getScopeId())) {
                            match = matchVisibilityScope(role, teamId, assignment.getScopeId());
                            if (match) {
                                inheritedFromTeamId = assignment.getScopeId();
                                matchedScope = "INHERITED_SUBTREE";
                            }
                        }
                    } else if (Objects.nonNull(organizationId)) {
                        // No specific target team (an org-level list/enumeration endpoint) — a team-scoped
                        // assignment within the queried org is enough to pass the capability gate; which
                        // specific rows the caller actually sees is handled separately by row-level filtering.
                        UUID assignmentTeamOrgId = organizationQueryPort.findTeamOrganizationId(assignment.getScopeId());
                        if (organizationId.equals(assignmentTeamOrgId)) {
                            match = true;
                            matchedScope = "ORG_LIST_TEAM_SCOPED";
                        }
                    }
                }
            }

            if (match) {
                matchedRoleName = role.getName();
                if (Objects.isNull(matchedScope)) matchedScope = assignment.getScopeType();

                AuthorizationDecision roleDecision = AuthorizationDecision.builder()
                    .isAllowed(true)
                    .matchedRoleName(matchedRoleName)
                    .matchedScope(matchedScope)
                    .inheritedFromTeamId(inheritedFromTeamId)
                    .reason("Role " + role.getName() + " matched with scope " + matchedScope)
                    .build();

                Optional<AuthorizationDecision> compositeAllow = compositeRuleEvaluator.evaluateDenyOverride(
                        capabilityKey, organizationId, ruleContext);
                if (compositeAllow.isPresent() && !compositeAllow.get().isAllowed()) {
                    return compositeAllow.get();
                }

                if (compositeAllow.isPresent()) {
                    return compositeAllow.get();
                }

                return roleDecision;
            }
        }

        Optional<AuthorizationDecision> compositeAllow = compositeRuleEvaluator.evaluateDenyOverride(
                capabilityKey, organizationId, ruleContext);
        if (compositeAllow.isPresent()) {
            return compositeAllow.get();
        }

        return AuthorizationDecision.builder()
            .isAllowed(false)
            .reason("Default deny - no matching role assignment or rule found")
            .build();
    }

    public Set<String> resolveEffectiveCapabilityKeys(UUID userId, UUID organizationId) {
        List<RoleAssignment> userAssignments = assignmentRepository.findByPrincipal(PRINCIPAL_USER, userId);

        List<UUID> userTeamIds = userAssignments.stream()
                .filter(a -> SCOPE_TEAM.equals(a.getScopeType()))
                .map(RoleAssignment::getScopeId)
                .filter(Objects::nonNull)
                .toList();

        List<RoleAssignment> allAssignments = new ArrayList<>(userAssignments);
        for (UUID teamId : userTeamIds) {
            allAssignments.addAll(assignmentRepository.findByPrincipal(PRINCIPAL_TEAM, teamId));
        }

        Set<UUID> roleIds = allAssignments.stream()
                .filter(a -> SCOPE_GLOBAL.equals(a.getScopeType())
                        || (SCOPE_ORGANIZATION.equals(a.getScopeType()) && Objects.nonNull(organizationId) && organizationId.equals(a.getScopeId()))
                        || SCOPE_TEAM.equals(a.getScopeType()))
                .map(RoleAssignment::getRoleId)
                .collect(Collectors.toSet());

        Set<UUID> activeRoleIds = roleRepository.findByIdIn(roleIds).stream()
                .filter(role -> role.getStatus() == RoleStatus.ACTIVE)
                .map(Role::getId)
                .collect(Collectors.toSet());

        Set<UUID> capabilityIds = roleRepository.findCapabilityIdsByRoleIds(activeRoleIds).values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toSet());

        return capabilityRepository.findByIdIn(capabilityIds).stream()
                .map(Capability::getKey)
                .collect(Collectors.toSet());
    }

    /**
     * Resolves the set of team ids visible to a user within an organization, based on their
     * active role assignments' visibilityScope. Optional.empty() means unrestricted (the user
     * has at least one assignment granting FULL_TREE visibility) — callers should skip filtering
     * in that case rather than treating an empty Optional as "no teams visible".
     */
    @Override
    public Optional<Set<UUID>> resolveVisibleTeamIds(UUID userId, UUID organizationId) {
        List<RoleAssignment> userAssignments = assignmentRepository.findByPrincipal(PRINCIPAL_USER, userId);

        List<UUID> userTeamIds = userAssignments.stream()
                .filter(a -> SCOPE_TEAM.equals(a.getScopeType()))
                .map(RoleAssignment::getScopeId)
                .filter(Objects::nonNull)
                .toList();

        List<RoleAssignment> allAssignments = new ArrayList<>(userAssignments);
        for (UUID teamId : userTeamIds) {
            allAssignments.addAll(assignmentRepository.findByPrincipal(PRINCIPAL_TEAM, teamId));
        }

        Set<UUID> roleIds = allAssignments.stream()
                .map(RoleAssignment::getRoleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<UUID, Role> rolesById = roleRepository.findByIdIn(roleIds).stream()
                .collect(Collectors.toMap(Role::getId, r -> r, (a, b) -> a));

        Set<UUID> visibleTeamIds = new HashSet<>();
        for (RoleAssignment assignment : allAssignments) {
            boolean assignmentInScope = SCOPE_GLOBAL.equals(assignment.getScopeType())
                    || (SCOPE_ORGANIZATION.equals(assignment.getScopeType()) && Objects.nonNull(organizationId) && organizationId.equals(assignment.getScopeId()))
                    || SCOPE_TEAM.equals(assignment.getScopeType());
            if (!assignmentInScope) continue;

            Role role = rolesById.get(assignment.getRoleId());
            if (Objects.isNull(role) || role.getStatus() != RoleStatus.ACTIVE) continue;

            VisibilityScope visibilityScope = role.getVisibilityScope();
            if (visibilityScope == VisibilityScope.FULL_TREE || SCOPE_GLOBAL.equals(assignment.getScopeType())) {
                return Optional.empty();
            }
            if (!SCOPE_TEAM.equals(assignment.getScopeType())) {
                // ORGANIZATION-scoped assignments without FULL_TREE don't grant any specific team visibility on their own
                continue;
            }

            UUID assignedTeamId = assignment.getScopeId();
            switch (visibilityScope) {
                case OWN_TEAM_ONLY -> visibleTeamIds.add(assignedTeamId);
                case DESCENDANTS -> {
                    visibleTeamIds.add(assignedTeamId);
                    visibleTeamIds.addAll(organizationQueryPort.findDescendantTeamIds(assignedTeamId));
                }
                case SAME_BRANCH -> {
                    UUID rootTeamId = organizationQueryPort.findRootTeamId(assignedTeamId);
                    visibleTeamIds.add(rootTeamId);
                    visibleTeamIds.addAll(organizationQueryPort.findDescendantTeamIds(rootTeamId));
                }
                case FULL_TREE -> {
                    return Optional.empty();
                }
            }
        }

        return Optional.of(visibleTeamIds);
    }

    private boolean isDepthInRoleScope(Integer depth, Role role) {
        Integer scopeMin = role.getHierarchyScopeMin();
        Integer scopeMax = role.getHierarchyScopeMax();
        if (Objects.isNull(scopeMin) && Objects.isNull(scopeMax)) return true;
        if (Objects.nonNull(scopeMin) && depth < scopeMin) return false;
        if (Objects.nonNull(scopeMax) && depth > scopeMax) return false;
        return true;
    }

    private boolean matchVisibilityScope(Role role, UUID targetTeamId, UUID assignedTeamId) {
        if (Objects.isNull(role.getVisibilityScope())) return true;

        return switch (role.getVisibilityScope()) {
            case OWN_TEAM_ONLY -> targetTeamId.equals(assignedTeamId);
            case DESCENDANTS -> true;
            case SAME_BRANCH -> true;
            case FULL_TREE -> true;
        };
    }

    private Map<String, Object> buildRuleContext(UUID userId, UUID organizationId, UUID teamId, Integer teamDepth, String moduleType) {
        Map<String, Object> subject = new HashMap<>();
        subject.put("id", Objects.nonNull(userId) ? userId.toString() : null);

        Map<String, Object> resource = new HashMap<>();
        resource.put("organizationId", Objects.nonNull(organizationId) ? organizationId.toString() : null);
        resource.put("teamId", Objects.nonNull(teamId) ? teamId.toString() : null);
        resource.put("teamDepth", teamDepth);
        resource.put("moduleType", moduleType);

        Map<String, Object> environment = new HashMap<>();
        environment.put("currentTime", System.currentTimeMillis());

        Map<String, Object> context = new HashMap<>();
        context.put("subject", subject);
        context.put("resource", resource);
        context.put("environment", environment);
        return context;
    }
}
