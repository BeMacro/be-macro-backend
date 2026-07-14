package com.bemacro.git.presentation.dto;

import java.time.Instant;

public record CommitDto(
    String sha,
    String author,
    String message,
    Instant committedAt
) {}
