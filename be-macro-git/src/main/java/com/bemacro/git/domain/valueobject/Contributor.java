package com.bemacro.git.domain.valueobject;

/**
 * Contributor represents a person who contributed to the codebase.
 * Used to identify authors, committers, and code owners.
 *
 * @param name contributor's name
 * @param email contributor's email address
 *
 * @author Ömer Karabaş
 */
public record Contributor(
        String name,
        String email
) {
    /**
     * Compact constructor with validation.
     */
    public Contributor {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be null or blank");
        }
    }
}
