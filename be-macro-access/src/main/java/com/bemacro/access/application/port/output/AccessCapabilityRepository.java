package com.bemacro.access.application.port.output;

import com.bemacro.access.domain.entity.Capability;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccessCapabilityRepository {

    List<Capability> findAll();

    Optional<Capability> findById(UUID id);

    Optional<Capability> findByKey(String key);

    Capability save(Capability capability);

    void backfillMissingVersions();
}
