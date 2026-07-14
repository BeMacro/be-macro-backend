package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.SCMType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DatasourceRepository {

    Optional<Datasource> findById(UUID id);

    Datasource save(Datasource datasource);

    List<Datasource> findAll();

    void delete(Datasource datasource);

    void deleteById(UUID id);

    boolean existsByName(String name);

    List<Datasource> findAllByStatus(DatasourceStatus status);

    List<Datasource> findAllByScmTypeIn(Collection<SCMType> scmTypes);
}