package com.bemacro.access.application.service;

import com.bemacro.access.application.port.output.AccessRoleAssignmentRepository;
import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.application.port.output.OrganizationQueryPort;
import com.bemacro.access.domain.entity.AuthorizationDecision;
import com.bemacro.access.domain.entity.Capability;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.domain.entity.RoleAssignment;
import com.bemacro.access.domain.valueobject.CapabilityKey;
import com.bemacro.access.domain.valueobject.ModuleScope;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import com.bemacro.identity.model.security.TeamVisibilityPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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
        Integer targetTeamDepth = teamId != null ? organizationQueryPort.findTeamDepthLevel(teamId) : null;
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

        Map<RoleAssignment, Role> assignmentRoleMap = new HashMap<>();
        for (RoleAssignment assignment : userAssignments) {
            roleRepository.findById(assignment.getRoleId()).ifPresent(role -> {
                assignmentRoleMap.put(assignment, role);
            });
        }

        List<RoleAssignment> teamAssignments = new ArrayList<>();
        for (UUID teamId_ : userTeamIds) {
            teamAssignments.addAll(assignmentRepository.findByPrincipal(PRINCIPAL_TEAM, teamId_));
        }
        for (RoleAssignment ta : teamAssignments) {
            roleRepository.findById(ta.getRoleId()).ifPresent(role -> {
                assignmentRoleMap.put(ta, role);
            });
        }

        String matchedRoleName = null;
        String matchedScope = null;
        UUID inheritedFromTeamId = null;

        for (Map.Entry<RoleAssignment, Role> entry : assignmentRoleMap.entrySet()) {
            RoleAssignment assignment = entry.getKey();
            Role role = entry.getValue();

            if (!"ACTIVE".equals(role.getStatus())) continue;

            List<UUID> capIds = roleRepository.findCapabilityIdsByRoleId(role.getId());
            boolean hasCapability = capabilityRepository.findByKey(capabilityKey)
                    .map(cap -> capIds.contains(cap.getId()))
                    .orElse(false);

            if (!hasCapability) continue;

            // Module scope check — if role has moduleScopes, capability must be in one of them
            if (role.getModuleScopes() != null && !role.getModuleScopes().isEmpty()) {
                CapabilityKey ck = CapabilityKey.fromKey(capabilityKey);
                // If no moduleType provided, fall back to capability's own module scope
                ModuleScope requiredModuleScope = (moduleType != null && !moduleType.isBlank())
                        ? ModuleScope.fromModuleType(moduleType)
                        : (ck != null ? ck.getModuleScope() : null);
                
                if (requiredModuleScope != null && !role.getModuleScopes().contains(requiredModuleScope)) {
                    continue;
                }
            }

            // Hierarchy depth-level check
            if (targetTeamDepth != null && !isDepthInRoleScope(targetTeamDepth, role)) {
                continue;
            }

            // Role's condition tree check
            if (role.getConditionTree() != null && !role.getConditionTree().isBlank()) {
                if (!compositeRuleEvaluator.evaluateRoleCondition(role.getConditionTree(), ruleContext)) {
                    continue;
                }
            }

            boolean match = false;
            switch (assignment.getScopeType()) {
                case SCOPE_GLOBAL -> match = true;
                case SCOPE_ORGANIZATION -> match = organizationId != null && organizationId.equals(assignment.getScopeId());
                case SCOPE_TEAM -> {
                    if (teamId != null && teamId.equals(assignment.getScopeId())) {
                        match = true;
                        matchedScope = "DIRECT_TEAM";
                    } else if (teamId != null) {
                        Set<UUID> ancestors = organizationQueryPort.findAncestorTeamIds(teamId);
                        if (ancestors.contains(assignment.getScopeId())) {
                            match = matchVisibilityScope(role, teamId, assignment.getScopeId());
                            if (match) {
                                inheritedFromTeamId = assignment.getScopeId();
                                matchedScope = "INHERITED_SUBTREE";
                            }
                        }
                    } else if (organizationId != null) {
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
                if (matchedScope == null) matchedScope = assignment.getScopeType();

                AuthorizationDecision roleDecision = AuthorizationDecision.builder()
                    .allowed(true)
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
            .allowed(false)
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
                        || (SCOPE_ORGANIZATION.equals(a.getScopeType()) && organizationId != null && organizationId.equals(a.getScopeId()))
                        || SCOPE_TEAM.equals(a.getScopeType()))
                .map(RoleAssignment::getRoleId)
                .collect(Collectors.toSet());

        Set<String> capabilityKeys = new HashSet<>();
        for (UUID roleId : roleIds) {
            roleRepository.findById(roleId)
                    .filter(role -> "ACTIVE".equals(role.getStatus()))
                    .ifPresent(role -> {
                        List<UUID> capIds = roleRepository.findCapabilityIdsByRoleId(role.getId());
                        for (UUID capId : capIds) {
                            capabilityRepository.findById(capId).ifPresent(cap -> capabilityKeys.add(cap.getKey()));
                        }
                    });
        }
        return capabilityKeys;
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

        Set<UUID> visibleTeamIds = new HashSet<>();
        for (RoleAssignment assignment : allAssignments) {
            boolean assignmentInScope = SCOPE_GLOBAL.equals(assignment.getScopeType())
                    || (SCOPE_ORGANIZATION.equals(assignment.getScopeType()) && organizationId != null && organizationId.equals(assignment.getScopeId()))
                    || SCOPE_TEAM.equals(assignment.getScopeType());
            if (!assignmentInScope) continue;

            Role role = roleRepository.findById(assignment.getRoleId()).orElse(null);
            if (role == null || !"ACTIVE".equals(role.getStatus())) continue;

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
        if (scopeMin == null && scopeMax == null) return true;
        if (scopeMin != null && depth < scopeMin) return false;
        if (scopeMax != null && depth > scopeMax) return false;
        return true;
    }

    private boolean matchVisibilityScope(Role role, UUID targetTeamId, UUID assignedTeamId) {
        if (role.getVisibilityScope() == null) return true;

        return switch (role.getVisibilityScope()) {
            case OWN_TEAM_ONLY -> targetTeamId.equals(assignedTeamId);
            case DESCENDANTS -> true;
            case SAME_BRANCH -> true;
            case FULL_TREE -> true;
        };
    }

    private Map<String, Object> buildRuleContext(UUID userId, UUID organizationId, UUID teamId, Integer teamDepth, String moduleType) {
        Map<String, Object> subject = new HashMap<>();
        subject.put("id", userId != null ? userId.toString() : null);

        Map<String, Object> resource = new HashMap<>();
        resource.put("organizationId", organizationId != null ? organizationId.toString() : null);
        resource.put("teamId", teamId != null ? teamId.toString() : null);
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
