package com.bemacro.identity.infrastructure.adapter.keycloak;

import com.bemacro.identity.model.security.KeycloakUserProvisioningPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@Profile("permit-all")
public class NoOpKeycloakUserProvisioningAdapter implements KeycloakUserProvisioningPort {

    @Override
    public String createUser(String email, String displayName) {
        log.warn("Keycloak provisioning disabled under permit-all profile — skipping user creation for {}", email);
        return UUID.randomUUID().toString();
    }

    @Override
    public void setTemporaryPassword(String keycloakSubject, String temporaryPassword) {
        log.warn("Keycloak provisioning disabled under permit-all profile — skipping password set for {}", keycloakSubject);
    }

    @Override
    public void enableUser(String keycloakSubject) {
        log.warn("Keycloak provisioning disabled under permit-all profile — skipping enable for {}", keycloakSubject);
    }

    @Override
    public void disableUser(String keycloakSubject) {
        log.warn("Keycloak provisioning disabled under permit-all profile — skipping disable for {}", keycloakSubject);
    }

    @Override
    public void sendRequiredAction(String keycloakSubject, String action) {
        log.warn("Keycloak provisioning disabled under permit-all profile — skipping required action for {}", keycloakSubject);
    }

    @Override
    public void deleteUser(String keycloakSubject) {
        log.warn("Keycloak provisioning disabled under permit-all profile — skipping delete for {}", keycloakSubject);
    }
}
