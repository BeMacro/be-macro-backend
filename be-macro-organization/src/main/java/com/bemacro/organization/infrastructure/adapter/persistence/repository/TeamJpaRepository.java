package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.domain.enums.TeamStatus;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamAncestorJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface TeamJpaRepository extends JpaRepository<TeamJpaEntity, UUID>, JpaSpecificationExecutor<TeamJpaEntity> {

    List<TeamJpaEntity> findByOrganizationId(UUID orgId);

    List<TeamJpaEntity> findByParentTeamId(UUID parentTeamId);

    @Query("SELECT t FROM TeamJpaEntity t JOIN FETCH t.level JOIN FETCH t.organization WHERE t.organization.id = :orgId ORDER BY t.depthLevel, t.name")
    List<TeamJpaEntity> findByOrganizationIdWithLevel(@Param("orgId") UUID orgId);

    @Query("SELECT t FROM TeamJpaEntity t WHERE t.organization.id = :orgId AND t.parentTeam IS NULL")
    List<TeamJpaEntity> findRootTeamsByOrganizationId(@Param("orgId") UUID orgId);

    @Query("SELECT ta.team.id FROM TeamAncestorJpaEntity ta WHERE ta.ancestor.id = :teamId")
    Set<UUID> findDescendantTeamIds(@Param("teamId") UUID teamId);

    @Query("SELECT ta.ancestor.id FROM TeamAncestorJpaEntity ta WHERE ta.team.id = :teamId")
    Set<UUID> findAncestorTeamIds(@Param("teamId") UUID teamId);

    long countByOrganizationId(UUID orgId);

    long countByParentTeamId(UUID parentTeamId);

    long countByLevelId(UUID levelId);

    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("UPDATE TeamJpaEntity t SET t.status = :status, t.lastModifiedAt = :now, t.version = t.version + 1 "
            + "WHERE t.id IN :ids")
    void bulkUpdateStatus(@Param("ids") Set<UUID> ids, @Param("status") TeamStatus status, @Param("now") Instant now);
}
