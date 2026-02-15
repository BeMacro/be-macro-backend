package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.Organization;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationRepository {
    
    Organization save(Organization organization);
    
    Optional<Organization> findById(UUID id);
    
    List<Organization> findAll();
    
    void deleteById(UUID id);
}
