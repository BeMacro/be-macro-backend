package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.domain.enums.UserStatus;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<UserJpaEntity, UUID> {

    Optional<UserJpaEntity> findByEmail(String email);

    List<UserJpaEntity> findByStatus(UserStatus status);

    boolean existsByEmail(String email);

    @Query("SELECT u FROM UserJpaEntity u JOIN u.identities i WHERE i = :identity")
    Optional<UserJpaEntity> findByIdentity(@Param("identity") String identity);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM UserJpaEntity u JOIN u.identities i WHERE i = :identity")
    boolean existsByIdentity(@Param("identity") String identity);

    Optional<UserJpaEntity> findByKeycloakSubject(String keycloakSubject);
}
