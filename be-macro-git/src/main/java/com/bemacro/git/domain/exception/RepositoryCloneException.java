package com.bemacro.git.domain.exception;

/**
 * Exception thrown when repository cloning fails.
 *
 * @author Ömer Karabaş
 */
public class RepositoryCloneException extends GitException {

    public RepositoryCloneException(String message) {
        super(message);
    }

    public RepositoryCloneException(String message, Throwable cause) {
        super(message, cause);
    }
}
