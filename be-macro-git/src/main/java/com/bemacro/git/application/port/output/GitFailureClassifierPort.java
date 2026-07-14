package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.valueobject.constants.FailureClassification;

/**
 * Port for classifying Git analysis failures as {@link FailureClassification#PERMANENT}
 * or {@link FailureClassification#TRANSIENT} without coupling the application
 * layer to JGit-specific exception types.
 */
public interface GitFailureClassifierPort {

    /**
     * Classifies a throwable thrown during git analysis. The cause chain is
     * walked so wrapped JGit exceptions are still recognized.
     *
     * @param throwable failure to classify
     * @return PERMANENT for deterministically missing/corrupt repository data,
     *         TRANSIENT otherwise
     */
    FailureClassification classify(Throwable throwable);
}