package com.bemacro.organization.application.service;

import com.bemacro.organization.application.port.output.OrganizationMembershipRepository;
import com.bemacro.organization.application.port.output.OrganizationRepository;
import com.bemacro.organization.application.port.output.TeamRepository;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationMembership;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.enums.MembershipStatus;
import com.bemacro.organization.domain.enums.OrganizationStatus;
import com.bemacro.organization.domain.enums.UserStatus;
import com.bemacro.organization.domain.exception.OrganizationNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizationMembershipTest {

    @Mock private OrganizationRepository organizationRepository;
    @Mock private TeamRepository teamRepository;
    @Mock private OrganizationMembershipRepository membershipRepository;
    @Mock private UserService userService;

    private OrganizationService organizationService;

    private final UUID orgId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID unknownId = UUID.randomUUID();
    private Organization organization;
    private User user;

    @BeforeEach
    void setUp() {
        organizationService = new OrganizationService(organizationRepository, teamRepository,
                membershipRepository, userService);

        organization = new Organization();
        organization.setId(orgId);
        organization.setName("Test Org");

        user = new User();
        user.setId(userId);
        user.setEmail("test@example.com");
        user.setStatus(UserStatus.ACTIVE);
    }

    @Nested
    @DisplayName("Membership management")
    class MembershipManagement {

        @Test
        @DisplayName("Add member should create active membership")
        void addMember_shouldCreateActiveMembership() {
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(organization));
            when(userService.findById(userId)).thenReturn(user);
            when(membershipRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            OrganizationMembership membership = organizationService.addMember(orgId, userId, "ADMIN", "EMPLOYEE");

            assertThat(membership.getRoleCode()).isEqualTo("ADMIN");
            assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
            assertThat(membership.getJoinedAt()).isNotNull();
        }

        @Test
        @DisplayName("Non-existent org should throw")
        void nonExistentOrg_shouldThrow() {
            when(organizationRepository.findById(unknownId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> organizationService.findMembers(unknownId))
                    .isInstanceOf(OrganizationNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Archive")
    class Archive {

        @Test
        @DisplayName("Archive should set status to ARCHIVED")
        void archive_shouldSetArchived() {
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(organization));
            when(organizationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Organization archived = organizationService.archive(orgId);

            assertThat(archived.getStatus()).isEqualTo(OrganizationStatus.ARCHIVED);
            assertThat(archived.getArchivedAt()).isNotNull();
        }

        @Test
        @DisplayName("Unarchive should set status back to ACTIVE")
        void unarchive_shouldSetActive() {
            organization.setStatus(OrganizationStatus.ARCHIVED);
            organization.setArchivedAt(Instant.now());
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(organization));
            when(organizationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            Organization unarchived = organizationService.unarchive(orgId);

            assertThat(unarchived.getStatus()).isEqualTo(OrganizationStatus.ACTIVE);
            assertThat(unarchived.getArchivedAt()).isNull();
        }
    }
}
