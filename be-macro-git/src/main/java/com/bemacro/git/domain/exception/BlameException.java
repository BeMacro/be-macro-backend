package com.bemacro.git.domain.exception;

/**
 * Exception thrown when blame analysis fails.
 *
 * @author Ömer Karabaş
 */
public class BlameException extends GitException {

    public BlameException(String message) {
        super(message);
    }

    public BlameException(String message, Throwable cause) {
        super(message, cause);
    }
}
