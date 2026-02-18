package com.bemacro.organization.domain.exception;

public class IdentityAlreadyExistsException extends OrganizationException {

    public IdentityAlreadyExistsException(String identity) {
        super(OrganizationErrorCode.IDENTITY_ALREADY_EXISTS,
              "Identity already exists: " + identity, identity);
        addMetadata("identity", identity);
    }
}
