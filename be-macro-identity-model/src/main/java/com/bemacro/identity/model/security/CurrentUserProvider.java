package com.bemacro.identity.model.security;

import java.util.Optional;

public interface CurrentUserProvider {
    Optional<CurrentUser> getCurrentUser();
}