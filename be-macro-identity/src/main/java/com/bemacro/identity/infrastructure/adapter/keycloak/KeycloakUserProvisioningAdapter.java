package com.bemacro.identity.infrastructure.adapter.keycloak;

import com.bemacro.identity.application.port.output.KeycloakUserProvisioningPort;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "spring.profiles.active", havingValue = "jwt")
public class KeycloakUserProvisioningAdapter implements KeycloakUserProvisioningPort {

    private final Keycloak keycloakAdmin;

    @Value("${keycloak.admin.target-realm:bemacro}")
    private String targetRealm;

    @Override
    public String createUser(String email, String displayName) {
        UsersResource users = keycloakAdmin.realm(targetRealm).users();

        UserRepresentation user = new UserRepresentation();
        user.setEmail(email);
        user.setUsername(email);
        user.setFirstName(displayName);
        user.setEnabled(true);
        user.setEmailVerified(true);

        try (Response response = users.create(user)) {
            if (response.getStatus() == 201) {
                String userId = extractUserId(response);
                log.info("Keycloak user created: {} with id={}", email, userId);
                return userId;
            } else if (response.getStatus() == 409) {
                List<UserRepresentation> existing = users.searchByEmail(email, true);
                if (!existing.isEmpty()) {
                    log.info("Keycloak user already exists: {}", email);
                    return existing.get(0).getId();
                }
            }
            log.warn("Keycloak user creation returned status: {}", response.getStatus());
            return null;
        }
    }

    @Override
    public void enableUser(String keycloakSubject) {
        keycloakAdmin.realm(targetRealm).users().get(keycloakSubject)
                .update(new UserRepresentation() {{ setEnabled(true); }});
        log.info("Keycloak user enabled: {}", keycloakSubject);
    }

    @Override
    public void disableUser(String keycloakSubject) {
        keycloakAdmin.realm(targetRealm).users().get(keycloakSubject)
                .update(new UserRepresentation() {{ setEnabled(false); }});
        log.info("Keycloak user disabled: {}", keycloakSubject);
    }

    @Override
    public void sendRequiredAction(String keycloakSubject, String action) {
        keycloakAdmin.realm(targetRealm).users().get(keycloakSubject)
                .executeActionsEmail(List.of(action));
        log.info("Keycloak required action sent: {} for {}", action, keycloakSubject);
    }

    private String extractUserId(Response response) {
        String location = response.getLocation().toString();
        return location.substring(location.lastIndexOf('/') + 1);
    }
}