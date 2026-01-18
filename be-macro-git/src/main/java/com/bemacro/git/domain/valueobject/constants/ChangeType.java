package com.bemacro.git.domain.valueobject.constants;

/**
 * Type of change applied to a file in a commit.
 *
 * @author Ömer Karabaş
 */
public enum ChangeType {

    /**
     * New file added.
     */
    ADD,

    /**
     * Existing file modified.
     */
    MODIFY,

    /**
     * File deleted.
     */
    DELETE,

    /**
     * File renamed (may include modifications).
     */
    RENAME,

    /**
     * File copied.
     */
    COPY
}
