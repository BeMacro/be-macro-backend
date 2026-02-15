package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.enums.DatasourceStatus;
import com.bemacro.datasource.model.enums.SCMType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface DatasourceRepository extends JpaRepository<Datasource, UUID> {

    List<Datasource> findAllByStatus(DatasourceStatus status);

    boolean existsByName(String name);

    List<Datasource> findAllByScmTypeIn(Collection<SCMType> scmTypes);
}
