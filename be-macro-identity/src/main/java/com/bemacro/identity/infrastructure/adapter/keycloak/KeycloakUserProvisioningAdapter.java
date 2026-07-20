package com.bemacro.identity.infrastructure.adapter.keycloak;

import com.bemacro.identity.model.security.KeycloakUserProvisioningPort;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.apache.commons.lang3.StringUtils;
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
        user.setFirstName(extractFirstName(displayName));
        user.setLastName(extractLastName(displayName));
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
            // Log the response body too (not just the status) — otherwise a 403 (missing
            // admin permission), 400 (validation error), or 5xx from Keycloak all look
            // identical in the logs and the real cause has to be guessed at.
            String errorBody = readErrorBodySafely(response);
            log.error("Keycloak user creation failed for {}: status={}, body={}", email, response.getStatus(), errorBody);
            return null;
        }
    }

    @Override
    public void setTemporaryPassword(String keycloakSubject, String temporaryPassword) {
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(temporaryPassword);
        credential.setTemporary(true);
        keycloakAdmin.realm(targetRealm).users().get(keycloakSubject).resetPassword(credential);
        log.info("Temporary password set for keycloakSubject={}", keycloakSubject);
    }

    @Override
    public void deleteUser(String keycloakSubject) {
        keycloakAdmin.realm(targetRealm).users().get(keycloakSubject).remove();
        log.info("Keycloak user deleted (rollback): {}", keycloakSubject);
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

    private String extractFirstName(String displayName) {
        if (StringUtils.isBlank(displayName)) {
            return "User";
        }
        return displayName.trim().split("\\s+", 2)[0];
    }

    private String extractLastName(String displayName) {
        if (StringUtils.isBlank(displayName)) {
            return "User";
        }
        String[] parts = displayName.trim().split("\\s+", 2);
        return parts.length > 1 ? parts[1] : parts[0];
    }

    private String extractUserId(Response response) {
        String location = response.getLocation().toString();
        return location.substring(location.lastIndexOf('/') + 1);
    }

    private String readErrorBodySafely(Response response) {
        try {
            return response.readEntity(String.class);
        } catch (RuntimeException e) {
            return "(unable to read response body: " + e.getMessage() + ")";
        }
    }
}