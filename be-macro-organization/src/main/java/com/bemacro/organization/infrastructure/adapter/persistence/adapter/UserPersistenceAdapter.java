package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.organization.application.port.output.UserRepository;
import com.bemacro.organization.domain.entity.User;
import com.bemacro.organization.domain.enums.UserStatus;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.UserJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserPersistenceAdapter implements UserRepository {

    private final UserJpaRepository jpaRepository;
    private final OrganizationDataAccessMapper mapper;

    @Override
    public User save(User user) {
        UserJpaEntity jpaEntity = mapper.toJpaEntity(user);
        // The domain entity carries no @Version; without copying the current DB version onto the
        // freshly-mapped (detached) entity, Hibernate can't tell an update from an insert and
        // rejects the save with a stale/uninitialized version error.
        if (user.getId() != null) {
            jpaRepository.findById(user.getId()).ifPresent(existing -> jpaEntity.setVersion(existing.getVersion()));
        }
        return mapper.toDomain(jpaRepository.save(jpaEntity));
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaRepository.findByEmail(email).map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByIdentity(String identity) {
        return jpaRepository.findByIdentity(identity).map(mapper::toDomain);
    }

    @Override
    public List<User> findByStatus(UserStatus status) {
        return jpaRepository.findByStatus(status).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<User> findAll() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public boolean existsByIdentity(String identity) {
        return jpaRepository.existsByIdentity(identity);
    }

    @Override
    public Optional<User> findByKeycloakSubject(String keycloakSubject) {
        return jpaRepository.findByKeycloakSubject(keycloakSubject).map(mapper::toDomain);
    }
}
