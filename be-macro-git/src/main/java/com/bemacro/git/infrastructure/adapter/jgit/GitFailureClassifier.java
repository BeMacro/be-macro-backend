package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.valueobject.constants.FailureClassification;
import org.eclipse.jgit.errors.CorruptObjectException;
import org.eclipse.jgit.errors.IncorrectObjectTypeException;
import org.eclipse.jgit.errors.MissingObjectException;

/**
 * Classifies JGit analysis failures as {@link FailureClassification#PERMANENT} or
 * {@link FailureClassification#TRANSIENT}.
 *
 * {@code MissingObjectException}/{@code CorruptObjectException}/{@code IncorrectObjectTypeException}
 * indicate deterministically missing or corrupt repository data — PERMANENT, retrying will not help.
 * Any other {@code IOException}/{@code GitAPIException} is treated as TRANSIENT.
 *
 * The cause chain is walked because domain exceptions (e.g. {@code BlameException}) wrap the
 * original JGit exception rather than exposing it directly.
 */
public final class GitFailureClassifier {

    private GitFailureClassifier() {
    }

    public static FailureClassification classify(Throwable throwable) {
        for (Throwable current = throwable; current != null; current = current.getCause()) {
            if (current instanceof MissingObjectException
                    || current instanceof CorruptObjectException
                    || current instanceof IncorrectObjectTypeException) {
                return FailureClassification.PERMANENT;
            }
        }
        return FailureClassification.TRANSIENT;
    }
}
