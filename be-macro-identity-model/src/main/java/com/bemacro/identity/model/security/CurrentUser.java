package com.bemacro.identity.model.security;

import java.util.UUID;

public interface CurrentUser {
    UUID getId();
    String getSubject();
    String getEmail();
    String getDisplayName();
    UUID getActiveOrganizationId();
    UUID getActiveTeamId();
}