package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class OrganizationNotFoundException extends RuntimeException {
    
    public OrganizationNotFoundException(UUID id) {
        super("Organization not found with id: " + id);
    }
}
