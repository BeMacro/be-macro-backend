package com.bemacro.git.domain.valueobject;

import java.util.Objects;

/**
 * Value object representing a Git commit SHA.
 * Provides type-safety for commit identifiers.
 *
 * @author Ömer Karabaş
 */
public record CommitSha(String value) {
    
    private static final int SHA_LENGTH = 40;
    private static final int SHORT_SHA_LENGTH = 7;
    
    /**
     * Compact constructor with validation.
     */
    public CommitSha {
        Objects.requireNonNull(value, "Commit SHA cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Commit SHA cannot be blank");
        }
        // Accept both short and full SHA
        if (value.length() != SHA_LENGTH && value.length() < SHORT_SHA_LENGTH) {
            throw new IllegalArgumentException("Invalid commit SHA length: " + value.length());
        }
    }
    
    /**
     * Creates a CommitSha from a string value.
     */
    public static CommitSha of(String value) {
        return new CommitSha(value);
    }
    
    /**
     * Returns short SHA (first 7 characters).
     */
    public String shortSha() {
        return value.length() >= SHORT_SHA_LENGTH 
            ? value.substring(0, SHORT_SHA_LENGTH) 
            : value;
    }
    
    @Override
    public String toString() {
        return value;
    }
}
