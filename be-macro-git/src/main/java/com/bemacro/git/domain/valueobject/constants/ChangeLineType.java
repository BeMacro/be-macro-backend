package com.bemacro.git.domain.valueobject.constants;

/**
 * Type of line change within a file.
 * Categorizes individual lines based on their previous and current state.
 *
 * @author Ömer Karabaş
 */
public enum ChangeLineType {

    /**
     * New line (no previous state).
     * The line exists in current commit but not in parent.
     */
    NEW,

    /**
     * Deleted line (no current state).
     * The line existed in parent but removed in current commit.
     */
    DELETED,

    /**
     * Modified line (both states exist with different content).
     * The line existed in parent and changed in current commit.
     */
    MODIFIED
}
