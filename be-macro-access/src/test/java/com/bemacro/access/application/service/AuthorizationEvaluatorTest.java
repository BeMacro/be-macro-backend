package com.bemacro.access.application.service;

import com.bemacro.access.application.port.output.AccessCapabilityRepository;
import com.bemacro.access.application.port.output.AccessRoleAssignmentRepository;
import com.bemacro.access.application.port.output.AccessRoleRepository;
import com.bemacro.access.application.port.output.OrganizationQueryPort;
import com.bemacro.access.domain.entity.AuthorizationDecision;
import com.bemacro.access.domain.entity.Capability;
import com.bemacro.access.domain.entity.Role;
import com.bemacro.access.domain.entity.RoleAssignment;
import com.bemacro.access.domain.enums.RoleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthorizationEvaluatorTest {

    @Mock private AccessRoleAssignmentRepository assignmentRepository;
    @Mock private AccessRoleRepository roleRepository;
    @Mock private AccessCapabilityRepository capabilityRepository;
    @Mock private OrganizationQueryPort organizationQueryPort;
    @Mock private CompositeRuleEvaluator compositeRuleEvaluator;

    private AuthorizationEvaluator evaluator;

    private final UUID userId = UUID.randomUUID();
    private final UUID orgId = UUID.randomUUID();
    private final UUID teamId = UUID.randomUUID();
    private final UUID parentTeamId = UUID.randomUUID();
    private final UUID siblingTeamId = UUID.randomUUID();
    private final UUID roleId = UUID.randomUUID();
    private final UUID capabilityId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        evaluator = new AuthorizationEvaluator(assignmentRepository, roleRepository,
                capabilityRepository, organizationQueryPort, compositeRuleEvaluator);
        lenient().when(compositeRuleEvaluator.evaluateDenyOverride(any(), any(), any()))
                .thenReturn(Optional.empty());
    }

    @Nested
    @DisplayName("Default deny")
    class DefaultDeny {

        @Test
        @DisplayName("User with no assignments should be denied")
        void noAssignments_shouldDeny() {
            when(assignmentRepository.findByPrincipal("USER", userId)).thenReturn(List.of());

            AuthorizationDecision decision = evaluator.evaluate("team.metric.read", userId, orgId, teamId, "TEAM");

            assertThat(decision.isAllowed()).isFalse();
            assertThat(decision.getReason()).contains("Default deny");
        }
    }

    @Nested
    @DisplayName("Subtree inheritance — 4 level team lead")
    class SubtreeInheritance {

        @Test
        @DisplayName("Lead with TEAM scope on parent should access descendant teams")
        void parentTeamScope_shouldInheritToDescendants() {
            RoleAssignment assignment = createAssignment(roleId, "USER", userId, "TEAM", parentTeamId);
            Role role = createRole("TEAM_LEAD", false);
            when(assignmentRepository.findByPrincipal("USER", userId)).thenReturn(List.of(assignment));
            when(roleRepository.findByIdIn(any())).thenReturn(List.of(role));
            when(roleRepository.findCapabilityIdsByRoleIds(any())).thenReturn(Map.of(roleId, List.of(capabilityId)));
            when(capabilityRepository.findByKey(any())).thenReturn(Optional.of(createCapability(capabilityId)));
            when(organizationQueryPort.findAncestorTeamIds(teamId)).thenReturn(Set.of(parentTeamId));

            AuthorizationDecision decision = evaluator.evaluate("team.metric.read", userId, orgId, teamId, "TEAM");

            assertThat(decision.isAllowed()).isTrue();
            assertThat(decision.getMatchedScope()).isEqualTo("INHERITED_SUBTREE");
            assertThat(decision.getInheritedFromTeamId()).isEqualTo(parentTeamId);
        }
    }

    @Nested
    @DisplayName("Sibling isolation")
    class SiblingIsolation {

        @Test
        @DisplayName("Lead with TEAM scope should NOT access sibling branches")
        void parentTeamScope_shouldNotAccessSiblings() {
            RoleAssignment assignment = createAssignment(roleId, "USER", userId, "TEAM", parentTeamId);
            Role role = createRole("TEAM_LEAD", false);
            when(assignmentRepository.findByPrincipal("USER", userId)).thenReturn(List.of(assignment));
            when(roleRepository.findByIdIn(any())).thenReturn(List.of(role));
            when(roleRepository.findCapabilityIdsByRoleIds(any())).thenReturn(Map.of(roleId, List.of(capabilityId)));
            when(capabilityRepository.findByKey(any())).thenReturn(Optional.of(createCapability(capabilityId)));
            when(organizationQueryPort.findAncestorTeamIds(siblingTeamId)).thenReturn(Set.of());

            AuthorizationDecision decision = evaluator.evaluate("team.metric.read", userId, orgId, siblingTeamId, "TEAM");

            assertThat(decision.isAllowed()).isFalse();
        }
    }

    @Nested
    @DisplayName("Composite rule integration")
    class CompositeRuleIntegration {

        @Test
        @DisplayName("Composite DENY should override role ALLOW")
        void compositeDeny_shouldOverrideRoleAllow() {
            RoleAssignment assignment = createAssignment(roleId, "USER", userId, "GLOBAL", null);
            Role role = createRole("MEMBER", false);
            lenient().when(assignmentRepository.findByPrincipal("USER", userId)).thenReturn(List.of(assignment));
            lenient().when(roleRepository.findByIdIn(any())).thenReturn(List.of(role));
            lenient().when(roleRepository.findCapabilityIdsByRoleIds(any())).thenReturn(Map.of(roleId, List.of(capabilityId)));
            lenient().when(capabilityRepository.findByKey(any())).thenReturn(Optional.of(createCapability(capabilityId)));
            when(compositeRuleEvaluator.evaluateDenyOverride(any(), any(), any()))
                    .thenReturn(Optional.of(AuthorizationDecision.builder()
                            .isAllowed(false)
                            .matchedRuleName("outsource-deny-rule")
                            .reason("Composite rule DENY matched: outsource-deny-rule")
                            .build()));

            AuthorizationDecision decision = evaluator.evaluate("team.metric.read", userId, orgId, teamId, "TEAM");

            assertThat(decision.isAllowed()).isFalse();
            assertThat(decision.getMatchedRuleName()).isEqualTo("outsource-deny-rule");
        }
    }

    @Nested
    @DisplayName("Custom role capability resolution")
    class CustomRoleCapability {

        @Test
        @DisplayName("Custom role with matching capability should allow")
        void customRoleWithMatchingCapability_shouldAllow() {
            RoleAssignment assignment = createAssignment(roleId, "USER", userId, "ORGANIZATION", orgId);
            Role role = createRole("CUSTOM_ROLE", false);
            when(assignmentRepository.findByPrincipal("USER", userId)).thenReturn(List.of(assignment));
            when(roleRepository.findByIdIn(any())).thenReturn(List.of(role));
            when(roleRepository.findCapabilityIdsByRoleIds(any())).thenReturn(Map.of(roleId, List.of(capabilityId)));
            when(capabilityRepository.findByKey(any())).thenReturn(Optional.of(createCapability(capabilityId)));

            AuthorizationDecision decision = evaluator.evaluate("team.metric.read", userId, orgId, null, "TEAM");

            assertThat(decision.isAllowed()).isTrue();
            assertThat(decision.getMatchedRoleName()).isEqualTo("CUSTOM_ROLE");
            assertThat(decision.getMatchedScope()).isEqualTo("ORGANIZATION");
        }
    }

    private RoleAssignment createAssignment(UUID roleId, String principalType, UUID principalId,
                                             String scopeType, UUID scopeId) {
        RoleAssignment a = new RoleAssignment();
        a.setId(UUID.randomUUID());
        a.setRoleId(roleId);
        a.setPrincipalType(principalType);
        a.setPrincipalId(principalId);
        a.setScopeType(scopeType);
        a.setScopeId(scopeId);
        a.setGrantedAt(Instant.now());
        return a;
    }

    private Role createRole(String name, boolean systemRole) {
        Role role = new Role();
        role.setId(roleId);
        role.setName(name);
        role.setSystemRole(systemRole);
        role.setStatus(RoleStatus.ACTIVE);
        return role;
    }

    private Capability createCapability(UUID id) {
        Capability capability = new Capability();
        capability.setId(id);
        capability.setKey("team.metric.read");
        return capability;
    }
}