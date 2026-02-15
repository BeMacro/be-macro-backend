package com.bemacro.organization.domain.exception;

public class IdentityAlreadyExistsException extends RuntimeException {
    
    public IdentityAlreadyExistsException(String identity) {
        super("Identity already exists: " + identity);
    }
}
