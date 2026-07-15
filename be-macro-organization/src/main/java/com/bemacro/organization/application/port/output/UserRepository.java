package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.enums.UserStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {
    
    User save(User user);
    
    Optional<User> findById(UUID id);
    
    Optional<User> findByEmail(String email);
    
    Optional<User> findByIdentity(String identity);
    
    List<User> findByStatus(UserStatus status);
    
    List<User> findAll();
    
    void deleteById(UUID id);
    
    boolean existsByEmail(String email);

    boolean existsByIdentity(String identity);

    Optional<User> findByKeycloakSubject(String keycloakSubject);
}
