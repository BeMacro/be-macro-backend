package com.bemacro.identity.model.security;

public interface KeycloakUserProvisioningPort {

    String createUser(String email, String displayName);

    void setTemporaryPassword(String keycloakSubject, String temporaryPassword);

    void enableUser(String keycloakSubject);

    void disableUser(String keycloakSubject);

    void sendRequiredAction(String keycloakSubject, String action);

    void deleteUser(String keycloakSubject);
}
