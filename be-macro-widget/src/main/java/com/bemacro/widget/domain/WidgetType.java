package com.bemacro.widget.domain;

/**
 * Interface for identifying widget types.
 * Modules should implement this interface using an Enum.
 */
public interface WidgetType {

    /**
     * @return The namespace of the widget (e.g., "GIT", "JIRA")
     */
    String getNamespace();

    /**
     * @return The specific name of the widget (e.g., "COMMIT_TRENDS")
     */
    String getName();

    /**
     * @return The full unique identifier (e.g., "GIT.COMMIT_TRENDS")
     */
    default String getFullType() {
        return getNamespace() + "." + getName();
    }
}
