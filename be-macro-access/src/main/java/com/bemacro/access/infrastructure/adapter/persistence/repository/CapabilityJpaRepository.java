package com.bemacro.access.infrastructure.adapter.persistence.repository;

import com.bemacro.access.infrastructure.adapter.persistence.entity.CapabilityJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface CapabilityJpaRepository extends JpaRepository<CapabilityJpaEntity, UUID> {

    Optional<CapabilityJpaEntity> findByKey(String key);

    // Rows inserted by the raw-SQL access schema migration never set a version, leaving it
    // NULL — an invalid state for an @Version-optimistic-locked entity that crashes any future
    // update (Hibernate can't increment a null version). One-time backfill closes that gap.
    @Modifying
    @Query("UPDATE CapabilityJpaEntity c SET c.version = 0 WHERE c.version IS NULL")
    void backfillMissingVersions();
}
