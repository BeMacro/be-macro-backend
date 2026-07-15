package com.bemacro.access.domain.valueobject;

public enum CapabilityKey {

    // Organization
    ORGANIZATION_VIEW("organization.view", ModuleScope.ORGANIZATION),
    ORGANIZATION_MANAGE("organization.manage", ModuleScope.ORGANIZATION),
    ORGANIZATION_MANAGE_MEMBERS("organization.manage_members", ModuleScope.ORGANIZATION),
    ORGANIZATION_MANAGE_TEAMS("organization.manage_teams", ModuleScope.ORGANIZATION),

    // Team
    TEAM_CREATE("team.create", ModuleScope.TEAM),
    TEAM_VIEW("team.view", ModuleScope.TEAM),
    TEAM_UPDATE("team.update", ModuleScope.TEAM),
    TEAM_DELETE("team.delete", ModuleScope.TEAM),
    TEAM_MEMBER_MANAGE("team.member.manage", ModuleScope.TEAM),
    TEAM_METRIC_READ("team.metric.read", ModuleScope.TEAM),
    TEAM_REPORT_READ("team.report.read", ModuleScope.TEAM),

    // User
    USER_CREATE("user.create", ModuleScope.ORGANIZATION),
    USER_VIEW("user.view", ModuleScope.ORGANIZATION),
    USER_UPDATE("user.update", ModuleScope.ORGANIZATION),
    USER_MANAGE("user.manage", ModuleScope.ORGANIZATION),

    // Module access
    MODULE_DORA_VIEW("module.dora.view", ModuleScope.MODULE_DORA),
    MODULE_DORA_MANAGE("module.dora.manage", ModuleScope.MODULE_DORA),
    MODULE_BOTTLENECK_VIEW("module.bottleneck.view", ModuleScope.MODULE_BOTTLENECK),
    MODULE_GIT_VIEW("module.git.view", ModuleScope.MODULE_GIT),
    MODULE_SPECIFICATION_VIEW("module.specification.view", ModuleScope.MODULE_SPECIFICATION),

    // Composite widgets
    WIDGET_CREATE("widget.create", ModuleScope.MODULE_WIDGET),
    WIDGET_MANAGE("widget.manage", ModuleScope.MODULE_WIDGET),
    WIDGET_VIEW("widget.view", ModuleScope.MODULE_WIDGET),

    // Settings & Config
    SETTINGS_VIEW("settings.view", ModuleScope.MODULE_SETTINGS),
    SETTINGS_MANAGE("settings.manage", ModuleScope.MODULE_SETTINGS),
    INTEGRATION_MANAGE("integration.manage", ModuleScope.MODULE_INTEGRATION);

    private final String key;
    private final ModuleScope moduleScope;

    CapabilityKey(String key, ModuleScope moduleScope) {
        this.key = key;
        this.moduleScope = moduleScope;
    }

    public String key() {
        return key;
    }

    public ModuleScope getModuleScope() {
        return moduleScope;
    }

    public static CapabilityKey fromKey(String key) {
        for (CapabilityKey ck : values()) {
            if (ck.key.equals(key)) return ck;
        }
        return null;
    }
}