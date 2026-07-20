package com.bemacro.identity.application.service;

import com.bemacro.identity.model.security.LocalUserRepositoryPort;
import com.bemacro.identity.model.security.UserSnapshot;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JitProvisioningServiceTest {

    @Mock
    private LocalUserRepositoryPort localUserRepository;

    private JitProvisioningService jitProvisioningService;

    private static final String KEYCLOAK_SUBJECT = "kc-subject-123";
    private static final String EMAIL = "user@example.com";
    private static final String DISPLAY_NAME = "Test User";

    @BeforeEach
    void setUp() {
        jitProvisioningService = new JitProvisioningService(localUserRepository);
    }

    @Nested
    @DisplayName("First-time provisioning")
    class FirstTimeProvisioning {

        @Test
        @DisplayName("New user should be created with PROVISIONED status")
        void newUser_shouldBeProvisioned() {
            when(localUserRepository.findByKeycloakSubject(KEYCLOAK_SUBJECT)).thenReturn(Optional.empty());
            when(localUserRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
            when(localUserRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UserSnapshot result = jitProvisioningService.provision(KEYCLOAK_SUBJECT, EMAIL, DISPLAY_NAME, true);

            assertThat(result.keycloakSubject()).isEqualTo(KEYCLOAK_SUBJECT);
            assertThat(result.email()).isEqualTo(EMAIL);
            assertThat(result.provisioningStatus()).isEqualTo("PROVISIONED");
            assertThat(result.source()).isEqualTo("keycloak");
            assertThat(result.status()).isEqualTo("ACTIVE");
            verify(localUserRepository).save(any());
        }
    }

    @Nested
    @DisplayName("Idempotency")
    class Idempotency {

        @Test
        @DisplayName("Second provision with same subject should return existing user")
        void sameSubject_shouldReturnExisting() {
            UserSnapshot existing = new UserSnapshot(
                    UUID.randomUUID(), EMAIL, DISPLAY_NAME, KEYCLOAK_SUBJECT,
                    "PROVISIONED", "keycloak", "ACTIVE", Instant.now());
            when(localUserRepository.findByKeycloakSubject(KEYCLOAK_SUBJECT)).thenReturn(Optional.of(existing));

            UserSnapshot result = jitProvisioningService.provision(KEYCLOAK_SUBJECT, EMAIL, DISPLAY_NAME, true);

            assertThat(result).isEqualTo(existing);
            verify(localUserRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Link existing user by email")
    class LinkByEmail {

        @Test
        @DisplayName("Existing user with same email should be linked to keycloak subject")
        void existingEmail_shouldBeLinked() {
            UserSnapshot existing = new UserSnapshot(
                    UUID.randomUUID(), EMAIL, "Old Name", null,
                    null, null, "ACTIVE", null);
            when(localUserRepository.findByKeycloakSubject(KEYCLOAK_SUBJECT)).thenReturn(Optional.empty());
            when(localUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existing));
            when(localUserRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            UserSnapshot result = jitProvisioningService.provision(KEYCLOAK_SUBJECT, EMAIL, DISPLAY_NAME, true);

            assertThat(result.keycloakSubject()).isEqualTo(KEYCLOAK_SUBJECT);
            assertThat(result.provisioningStatus()).isEqualTo("LINKED");
            verify(localUserRepository).save(any());
        }

        @Test
        @DisplayName("Existing user with same but unverified email must NOT be linked (account-takeover guard)")
        void existingEmail_unverified_shouldBeRejected() {
            UserSnapshot existing = new UserSnapshot(
                    UUID.randomUUID(), EMAIL, "Old Name", null,
                    null, null, "ACTIVE", null);
            when(localUserRepository.findByKeycloakSubject(KEYCLOAK_SUBJECT)).thenReturn(Optional.empty());
            when(localUserRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existing));

            org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                            jitProvisioningService.provision(KEYCLOAK_SUBJECT, EMAIL, DISPLAY_NAME, false))
                    .isInstanceOf(com.bemacro.exception.ForbiddenException.class);

            verify(localUserRepository, never()).save(any());
        }
    }
}