package com.bemacro.access.infrastructure.adapter.persistence.repository;

import com.bemacro.access.infrastructure.adapter.persistence.entity.RoleCapabilityJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface RoleCapabilityJpaRepository extends JpaRepository<RoleCapabilityJpaEntity, UUID> {

    List<RoleCapabilityJpaEntity> findByRoleId(UUID roleId);

    List<RoleCapabilityJpaEntity> findByRoleIdIn(Collection<UUID> roleIds);

    // A bulk JPQL delete executes immediately against the DB, unlike a derived delete-by query
    // (which loads entities into the persistence context and only removes them at flush time —
    // that flush can be ordered after a same-transaction re-insert of the same (roleId, capabilityId)
    // pair, tripping the unique constraint whenever a role's capability set is re-saved with overlap).
    @Modifying
    @Query("DELETE FROM RoleCapabilityJpaEntity r WHERE r.roleId = :roleId")
    void deleteByRoleId(@Param("roleId") UUID roleId);
}