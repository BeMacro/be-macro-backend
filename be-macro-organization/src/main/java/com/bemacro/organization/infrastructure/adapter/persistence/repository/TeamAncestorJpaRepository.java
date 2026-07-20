package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamAncestorJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.UUID;

public interface TeamAncestorJpaRepository extends JpaRepository<TeamAncestorJpaEntity, UUID> {

    @Modifying
    @Query("DELETE FROM TeamAncestorJpaEntity ta WHERE ta.team.id IN :teamIds")
    void deleteByTeamIdIn(@Param("teamIds") Collection<UUID> teamIds);
}
