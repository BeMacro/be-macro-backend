package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class UserNotFoundException extends OrganizationException {

    public UserNotFoundException(UUID id) {
        super(OrganizationErrorCode.USER_NOT_FOUND,
              "User not found with id: " + id, id);
        addMetadata("userId", id);
    }

    public static UserNotFoundException byEmail(String email) {
        UserNotFoundException ex = new UserNotFoundException(
            OrganizationErrorCode.USER_NOT_FOUND,
            "User not found with email: " + email, email);
        ex.addMetadata("email", email);
        return ex;
    }

    public static UserNotFoundException byIdentity(String identity) {
        UserNotFoundException ex = new UserNotFoundException(
            OrganizationErrorCode.USER_NOT_FOUND,
            "User not found with identity: " + identity, identity);
        ex.addMetadata("identity", identity);
        return ex;
    }

    private UserNotFoundException(OrganizationErrorCode errorCode, String message, Object... params) {
        super(errorCode, message, params);
    }
}
