package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.exception.BlameException;
import com.bemacro.git.domain.valueobject.constants.FailureClassification;
import org.eclipse.jgit.errors.CorruptObjectException;
import org.eclipse.jgit.errors.IncorrectObjectTypeException;
import org.eclipse.jgit.errors.MissingObjectException;
import org.eclipse.jgit.lib.ObjectId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the PERMANENT/TRANSIENT split used to make analysis failures visible
 * instead of disappearing behind a silent null/empty return (Faz B).
 */
class GitFailureClassifierTest {

    @Nested
    @DisplayName("Deterministic repository-data failures classify as PERMANENT")
    class PermanentFailures {

        @Test
        @DisplayName("MissingObjectException should classify as PERMANENT")
        void missingObjectException_shouldClassifyAsPermanent() {
            // Given
            ObjectId objectId = ObjectId.fromString("0000000000000000000000000000000000000001");
            Exception exception = new MissingObjectException(objectId, "blob");

            // When
            FailureClassification classification = GitFailureClassifier.classify(exception);

            // Then
            assertThat(classification).isEqualTo(FailureClassification.PERMANENT);
        }

        @Test
        @DisplayName("CorruptObjectException should classify as PERMANENT")
        void corruptObjectException_shouldClassifyAsPermanent() {
            // Given
            Exception exception = new CorruptObjectException("corrupt tree");

            // When
            FailureClassification classification = GitFailureClassifier.classify(exception);

            // Then
            assertThat(classification).isEqualTo(FailureClassification.PERMANENT);
        }

        @Test
        @DisplayName("IncorrectObjectTypeException should classify as PERMANENT")
        void incorrectObjectTypeException_shouldClassifyAsPermanent() {
            // Given
            ObjectId objectId = ObjectId.fromString("0000000000000000000000000000000000000002");
            Exception exception = new IncorrectObjectTypeException(objectId, "commit");

            // When
            FailureClassification classification = GitFailureClassifier.classify(exception);

            // Then
            assertThat(classification).isEqualTo(FailureClassification.PERMANENT);
        }

        @Test
        @DisplayName("A PERMANENT cause wrapped by a domain exception should still classify as PERMANENT")
        void wrappedPermanentCause_shouldClassifyAsPermanent() {
            // Given — BlameExtractor wraps the raw JGit exception in BlameException
            CorruptObjectException rootCause = new CorruptObjectException("corrupt blob");
            BlameException wrapped = new BlameException("Blame operation failed", rootCause);

            // When
            FailureClassification classification = GitFailureClassifier.classify(wrapped);

            // Then
            assertThat(classification).isEqualTo(FailureClassification.PERMANENT);
        }
    }

    @Nested
    @DisplayName("Other I/O and API failures classify as TRANSIENT")
    class TransientFailures {

        @Test
        @DisplayName("Plain IOException should classify as TRANSIENT")
        void plainIOException_shouldClassifyAsTransient() {
            // Given
            Exception exception = new IOException("disk read error");

            // When
            FailureClassification classification = GitFailureClassifier.classify(exception);

            // Then
            assertThat(classification).isEqualTo(FailureClassification.TRANSIENT);
        }

        @Test
        @DisplayName("Wrapped IOException without a PERMANENT cause should classify as TRANSIENT")
        void wrappedTransientCause_shouldClassifyAsTransient() {
            // Given
            BlameException wrapped = new BlameException("Blame operation failed", new IOException("timeout"));

            // When
            FailureClassification classification = GitFailureClassifier.classify(wrapped);

            // Then
            assertThat(classification).isEqualTo(FailureClassification.TRANSIENT);
        }
    }
}
