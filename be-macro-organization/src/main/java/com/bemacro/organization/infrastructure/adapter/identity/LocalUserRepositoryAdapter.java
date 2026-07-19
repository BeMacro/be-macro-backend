package com.bemacro.organization.infrastructure.adapter.identity;

import com.bemacro.identity.model.security.LocalUserRepositoryPort;
import com.bemacro.identity.model.security.UserSnapshot;
import com.bemacro.organization.application.port.output.UserRepository;
import com.bemacro.organization.domain.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class LocalUserRepositoryAdapter implements LocalUserRepositoryPort {

    private final UserRepository userRepository;

    @Override
    public Optional<UserSnapshot> findByKeycloakSubject(String keycloakSubject) {
        return userRepository.findByKeycloakSubject(keycloakSubject)
                .map(this::toSnapshot);
    }

    @Override
    public Optional<UserSnapshot> findByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(this::toSnapshot);
    }

    @Override
    public UserSnapshot save(UserSnapshot snapshot) {
        User user;
        if (snapshot.id() != null) {
            user = userRepository.findById(snapshot.id())
                    .orElseGet(() -> new User());
        } else {
            user = new User();
        }

        user.setEmail(snapshot.email());
        user.setFullName(snapshot.fullName());
        user.setKeycloakSubject(snapshot.keycloakSubject());
        user.setProvisioningStatus(snapshot.provisioningStatus());
        user.setSource(snapshot.source());
        user.setLastLoginAt(snapshot.lastLoginAt());

        User saved = userRepository.save(user);
        return toSnapshot(saved);
    }

    private UserSnapshot toSnapshot(User user) {
        return new UserSnapshot(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getKeycloakSubject(),
                user.getProvisioningStatus(),
                user.getSource(),
                user.getStatus() != null ? user.getStatus().name() : null,
                user.getLastLoginAt()
        );
    }
}