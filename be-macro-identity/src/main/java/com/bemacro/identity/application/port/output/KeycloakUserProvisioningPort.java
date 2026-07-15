package com.bemacro.identity.application.port.output;

public interface KeycloakUserProvisioningPort {

    String createUser(String email, String displayName);

    void enableUser(String keycloakSubject);

    void disableUser(String keycloakSubject);

    void sendRequiredAction(String keycloakSubject, String action);
}