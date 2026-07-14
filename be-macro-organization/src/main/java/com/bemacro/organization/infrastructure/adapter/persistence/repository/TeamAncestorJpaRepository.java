package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamAncestorJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TeamAncestorJpaRepository extends JpaRepository<TeamAncestorJpaEntity, UUID> {
}
