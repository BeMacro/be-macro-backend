package com.bemacro.organization.application.service;

import com.bemacro.organization.application.port.output.InviteRepository;
import com.bemacro.organization.application.port.output.OrganizationMembershipRepository;
import com.bemacro.organization.application.port.output.OrganizationRepository;
import com.bemacro.organization.domain.entity.Invite;
import com.bemacro.organization.domain.entity.Organization;
import com.bemacro.organization.domain.entity.OrganizationMembership;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.enums.InviteStatus;
import com.bemacro.organization.domain.enums.MembershipStatus;
import com.bemacro.organization.domain.exception.OrganizationNotFoundException;
import com.bemacro.organization.domain.exception.UserNotFoundException;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ConflictException;
import com.bemacro.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class InviteService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final InviteRepository inviteRepository;
    private final UserService userService;

    public String createInvite(UUID organizationId, String email, String roleCode, UUID invitedBy) {
        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new OrganizationNotFoundException(organizationId));

        // Check if invite already exists
        inviteRepository.findByOrganizationIdAndEmail(organizationId, email)
                .ifPresent(existing -> {
                    throw new ConflictException("organization.error.inviteAlreadyExists");
                });

        Invite invite = new Invite();
        invite.setOrganization(organization);
        invite.setEmail(email);
        invite.setRoleCode(roleCode);
        invite.setToken(UUID.randomUUID().toString());
        invite.setStatus(InviteStatus.PENDING);
        invite.setInvitedBy(invitedBy);
        invite.setCreatedAt(Instant.now());
        invite.setExpiresAt(Instant.now().plus(Duration.ofDays(7))); // 7 days expiry

        Invite saved = inviteRepository.save(invite);
        return saved.getToken();
    }

    public OrganizationMembership acceptInvite(String token, UUID userId) {
        Invite invite = inviteRepository.findByToken(token)
                .orElseThrow(() -> new com.bemacro.exception.ResourceNotFoundException("Invite", token));

        if (invite.getStatus() != InviteStatus.PENDING) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "organization.error.inviteNotPending");
        }

        if (invite.getExpiresAt() != null && invite.getExpiresAt().isBefore(Instant.now())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "organization.error.inviteExpired");
        }

        User user = userService.findById(userId);

        // The invite was sent to a specific email address; without this check,
        // anyone who obtains the token (forwarded email, leaked link) could accept
        // it under their own account regardless of who it was addressed to.
        if (!invite.getEmail().equalsIgnoreCase(user.getEmail())) {
            throw new com.bemacro.exception.ForbiddenException(
                    "organization.error.inviteEmailMismatch");
        }

        OrganizationMembership membership = new OrganizationMembership();
        membership.setOrganization(invite.getOrganization());
        membership.setUser(user);
        membership.setRoleCode(invite.getRoleCode());
        membership.setJoinedAt(Instant.now());
        membership.setStatus(MembershipStatus.ACTIVE);

        OrganizationMembership saved = membershipRepository.save(membership);

        // Update invite status
        invite.setStatus(InviteStatus.ACCEPTED);
        invite.setAcceptedAt(Instant.now());
        inviteRepository.save(invite);

        return saved;
    }
}
