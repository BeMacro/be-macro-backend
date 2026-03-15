package com.bemacro.organization.infrastructure.adapter.persistence;

import com.bemacro.organization.domain.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface TeamJpaRepository extends JpaRepository<Team, UUID>, JpaSpecificationExecutor<Team> {

    List<Team> findByOrganizationId(UUID orgId);

    List<Team> findByParentTeamId(UUID parentTeamId);

    @Query("SELECT t FROM Team t JOIN FETCH t.level JOIN FETCH t.organization WHERE t.organization.id = :orgId ORDER BY t.depthLevel, t.name")
    List<Team> findByOrganizationIdWithLevel(@Param("orgId") UUID orgId);

    @Query("SELECT t FROM Team t WHERE t.organization.id = :orgId AND t.parentTeam IS NULL")
    List<Team> findRootTeamsByOrganizationId(@Param("orgId") UUID orgId);

    @Query("SELECT ta.team.id FROM TeamAncestor ta WHERE ta.ancestor.id = :teamId")
    Set<UUID> findDescendantTeamIds(@Param("teamId") UUID teamId);

    @Query("SELECT ta.ancestor.id FROM TeamAncestor ta WHERE ta.team.id = :teamId")
    Set<UUID> findAncestorTeamIds(@Param("teamId") UUID teamId);

    long countByOrganizationId(UUID orgId);

    long countByParentTeamId(UUID parentTeamId);

    long countByLevelId(UUID levelId);
}
