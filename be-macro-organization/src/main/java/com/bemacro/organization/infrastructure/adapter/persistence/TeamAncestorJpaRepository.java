package com.bemacro.organization.infrastructure.adapter.persistence;

import com.bemacro.organization.domain.entity.TeamAncestor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TeamAncestorJpaRepository extends JpaRepository<TeamAncestor, UUID> {
}
