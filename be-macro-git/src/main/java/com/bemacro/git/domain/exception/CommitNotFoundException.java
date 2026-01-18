package com.bemacro.git.domain.exception;

/**
 * Exception thrown when a commit is not found.
 *
 * @author Ömer Karabaş
 */
public class CommitNotFoundException extends GitException {

    public CommitNotFoundException(String commitSha) {
        super("Commit not found: " + commitSha);
    }
}
