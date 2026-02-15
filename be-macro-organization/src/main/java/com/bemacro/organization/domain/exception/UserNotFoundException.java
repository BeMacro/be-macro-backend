package com.bemacro.organization.domain.exception;

import java.util.UUID;

public class UserNotFoundException extends RuntimeException {
    
    public UserNotFoundException(UUID id) {
        super("User not found with id: " + id);
    }
    
    public static UserNotFoundException byEmail(String email) {
        return new UserNotFoundException("email: " + email);
    }
    
    public static UserNotFoundException byIdentity(String identity) {
        return new UserNotFoundException("identity: " + identity);
    }
    
    private UserNotFoundException(String message) {
        super("User not found with " + message);
    }
}
