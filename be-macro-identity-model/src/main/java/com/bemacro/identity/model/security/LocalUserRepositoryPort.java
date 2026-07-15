package com.bemacro.identity.model.security;

import java.util.Optional;

public interface LocalUserRepositoryPort {

    Optional<UserSnapshot> findByKeycloakSubject(String keycloakSubject);

    Optional<UserSnapshot> findByEmail(String email);

    UserSnapshot save(UserSnapshot userSnapshot);
}