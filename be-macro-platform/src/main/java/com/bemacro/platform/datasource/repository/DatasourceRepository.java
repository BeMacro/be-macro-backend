package com.bemacro.platform.datasource.repository;

import com.bemacro.platform.datasource.domain.entity.Datasource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

@Repository
public interface DatasourceRepository extends JpaRepository<Datasource, UUID>, JpaSpecificationExecutor<Datasource> {

    // Soft delete handling is typically done via @SQLDelete on entity,
    // but finding ACTIVE only requires a filter or custom methods if @Where is not
    // used globally.
    // Since we commented out @Where in SoftDeletableEntity, we need explicit
    // queries or a base repository.

    List<Datasource> findByEnabledTrue();

    Optional<Datasource> findByIdAndEnabledTrue(UUID id);

    boolean existsByNameAndEnabledTrue(String name);
}
