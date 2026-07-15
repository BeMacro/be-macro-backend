package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.InviteJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InviteJpaRepository extends JpaRepository<InviteJpaEntity, UUID> {

    Optional<InviteJpaEntity> findByToken(String token);

    Optional<InviteJpaEntity> findByOrganizationIdAndEmail(UUID organizationId, String email);
}