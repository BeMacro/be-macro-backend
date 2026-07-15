package com.bemacro.access.presentation.context;

import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.UUID;

@Getter
@Setter
@Component
@RequestScope
public class RequestScopeContext {

    private UUID organizationId;
    private UUID teamId;
    private String moduleType;
    private String requestPath;

    public boolean hasTeamScope() {
        return teamId != null;
    }

    public boolean hasOrganizationScope() {
        return organizationId != null;
    }

    public boolean hasModuleType() {
        return moduleType != null;
    }
}