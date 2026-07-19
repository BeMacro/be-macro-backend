package com.bemacro.access.application.port.output;

import com.bemacro.access.domain.entity.Capability;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccessCapabilityRepository {

    List<Capability> findAll();

    Optional<Capability> findById(UUID id);

    List<Capability> findByIdIn(Collection<UUID> ids);

    Optional<Capability> findByKey(String key);

    Capability save(Capability capability);

    void backfillMissingVersions();
}
