package com.bemacro.identity.application.service;

import com.bemacro.exception.ForbiddenException;
import com.bemacro.identity.model.security.LocalUserRepositoryPort;
import com.bemacro.identity.model.security.UserSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class JitProvisioningService {

    private static final Duration LAST_LOGIN_STAMP_INTERVAL = Duration.ofMinutes(5);

    private final LocalUserRepositoryPort localUserRepository;

    @Transactional
    public UserSnapshot provision(String keycloakSubject, String email, String displayName, boolean emailVerified) {
        Optional<UserSnapshot> existing = localUserRepository.findByKeycloakSubject(keycloakSubject);
        if (existing.isPresent()) {
            UserSnapshot user = existing.get();
            boolean changed = false;
            String updatedEmail = user.email();
            String updatedFullName = user.fullName();
            if (!email.equals(user.email())) {
                updatedEmail = email;
                changed = true;
            }
            if (displayName != null && !displayName.equals(user.fullName())) {
                updatedFullName = displayName;
                changed = true;
            }

            Instant now = Instant.now();
            boolean shouldStampLastLogin = user.lastLoginAt() == null
                    || user.lastLoginAt().isBefore(now.minus(LAST_LOGIN_STAMP_INTERVAL));

            if (changed || shouldStampLastLogin) {
                UserSnapshot updated = new UserSnapshot(
                        user.id(), updatedEmail, updatedFullName, keycloakSubject,
                        user.provisioningStatus(), user.source(), user.status(),
                        shouldStampLastLogin ? now : user.lastLoginAt());
                return localUserRepository.save(updated);
            }
            return user;
        }

        Optional<UserSnapshot> byEmail = localUserRepository.findByEmail(email);
        if (byEmail.isPresent()) {
            // Only auto-link an existing account to this new Keycloak subject when the
            // IdP itself vouches that this email address is verified. Otherwise a
            // federated/broker identity carrying someone else's (unverified) email
            // claim could get silently linked to that person's existing account —
            // an account-takeover path. The `email` column is UNIQUE, so we can't
            // silently provision a second row for the same address either; refuse.
            if (!emailVerified) {
                log.warn("Refusing to link keycloakSubject={} to existing user {}: email not verified by IdP",
                        keycloakSubject, email);
                throw new ForbiddenException("Email address is not verified; cannot link to an existing account");
            }
            UserSnapshot user = byEmail.get();
            UserSnapshot linked = new UserSnapshot(
                    user.id(), user.email(), user.fullName(), keycloakSubject,
                    "LINKED", user.source(), user.status(), Instant.now());
            log.info("Linked existing user {} to keycloakSubject={}", email, keycloakSubject);
            return localUserRepository.save(linked);
        }

        UserSnapshot newUser = new UserSnapshot(
                null, email, displayName != null ? displayName : email,
                keycloakSubject, "PROVISIONED", "keycloak", "ACTIVE", Instant.now());
        log.info("JIT provisioned new user: {} with keycloakSubject={}", email, keycloakSubject);
        return localUserRepository.save(newUser);
    }
}