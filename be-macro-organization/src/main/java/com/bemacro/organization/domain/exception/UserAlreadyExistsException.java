package com.bemacro.organization.domain.exception;

public class UserAlreadyExistsException extends OrganizationException {

    public UserAlreadyExistsException(String email) {
        super(OrganizationErrorCode.USER_ALREADY_EXISTS,
              "User already exists with email: " + email, email);
        addMetadata("email", email);
    }
}
