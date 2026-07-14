package com.bemacro.git.presentation.dto;

public record PullRequestDto(
    String id,
    String title,
    String author,
    String state
) {}
