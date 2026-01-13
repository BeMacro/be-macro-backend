package com.bemacro.datasource.repository;

import com.bemacro.datasource.domain.entity.Datasource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DatasourceRepository extends JpaRepository<Datasource, UUID> {

    Optional<Datasource> findByIdAndEnabledTrue(UUID id);

    List<Datasource> findAllByEnabledTrue();
}
