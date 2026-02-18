package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class OrganizationNotFoundException extends OrganizationException {

    public OrganizationNotFoundException(UUID id) {
        super(OrganizationErrorCode.ORGANIZATION_NOT_FOUND,
              "Organization not found with id: " + id, id);
        addMetadata("organizationId", id);
    }
}
