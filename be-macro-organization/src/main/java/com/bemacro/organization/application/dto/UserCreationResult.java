package com.bemacro.organization.application.dto;

import com.bemacro.organization.domain.entity.User;

public record UserCreationResult(User user, String temporaryPassword) {
}
