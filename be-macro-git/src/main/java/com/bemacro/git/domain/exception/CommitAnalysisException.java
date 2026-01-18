package com.bemacro.git.domain.exception;

/**
 * Exception thrown when commit analysis fails.
 *
 * @author Ömer Karabaş
 */
public class CommitAnalysisException extends GitException {

    private final String commitSha;

    public CommitAnalysisException(String commitSha, String message) {
        super(String.format("Commit analysis failed for %s: %s", commitSha, message));
        this.commitSha = commitSha;
    }

    public CommitAnalysisException(String commitSha, String message, Throwable cause) {
        super(String.format("Commit analysis failed for %s: %s", commitSha, message), cause);
        this.commitSha = commitSha;
    }

    public String getCommitSha() {
        return commitSha;
    }
}
