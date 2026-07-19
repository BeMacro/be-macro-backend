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
    TEAM_METRIC_PROVIDER_MANAGE("team.metric_provider.manage", ModuleScope.TEAM),
    TEAM_REPORT_READ("team.report.read", ModuleScope.TEAM),
    SCORECARD_VIEW("scorecard.view", ModuleScope.TEAM),
    SCORECARD_MANAGE("scorecard.manage", ModuleScope.TEAM),

    // User
    USER_CREATE("user.create", ModuleScope.ORGANIZATION),
    USER_VIEW("user.view", ModuleScope.ORGANIZATION),
    USER_UPDATE("user.update", ModuleScope.ORGANIZATION),
    USER_MANAGE("user.manage", ModuleScope.ORGANIZATION),

    // Module access
    DORA_VIEW("dora.view", ModuleScope.MODULE_DORA),
    DORA_MANAGE("dora.manage", ModuleScope.MODULE_DORA),
    GIT_VIEW("git.view", ModuleScope.MODULE_GIT),
    DEVELOPMENT_MANAGE("development.manage", ModuleScope.MODULE_GIT),
    SCM_READ("scm.read", ModuleScope.MODULE_INTEGRATION),
    SPECIFICATION_VIEW("specification.view", ModuleScope.MODULE_SPECIFICATION),
    SPECIFICATION_MANAGE("specification.manage", ModuleScope.MODULE_SPECIFICATION),

    // Datasource
    DATASOURCE_VIEW("datasource.view", ModuleScope.MODULE_DATASOURCE),
    DATASOURCE_MANAGE("datasource.manage", ModuleScope.MODULE_DATASOURCE),

    // Composite widgets
    WIDGET_CREATE("widget.create", ModuleScope.MODULE_WIDGET),
    WIDGET_MANAGE("widget.manage", ModuleScope.MODULE_WIDGET),
    WIDGET_VIEW("widget.view", ModuleScope.MODULE_WIDGET),

    // Settings & Config
    SETTINGS_WORK_SCHEDULE_VIEW("settings.work_schedule.view", ModuleScope.MODULE_SETTINGS),
    SETTINGS_WORK_SCHEDULE_MANAGE("settings.work_schedule.manage", ModuleScope.MODULE_SETTINGS),
    SETTINGS_GLOBAL_DEVELOPMENT_VIEW("settings.global_development.view", ModuleScope.MODULE_SETTINGS),
    SETTINGS_GLOBAL_DEVELOPMENT_MANAGE("settings.global_development.manage", ModuleScope.MODULE_SETTINGS),
    SETTINGS_SCHEDULER_VIEW("settings.scheduler.view", ModuleScope.MODULE_SETTINGS),
    SETTINGS_SCHEDULER_MANAGE("settings.scheduler.manage", ModuleScope.MODULE_SETTINGS),
    INTEGRATION_MANAGE("integration.manage", ModuleScope.MODULE_INTEGRATION),

    // Bottleneck
    BOTTLENECK_VIEW("bottleneck.view", ModuleScope.MODULE_BOTTLENECK),
    BOTTLENECK_MANAGE("bottleneck.manage", ModuleScope.MODULE_BOTTLENECK),
    BOTTLENECK_COMPOSITE_RULE_CREATE("bottleneck.composite_rule.create", ModuleScope.MODULE_BOTTLENECK),
    BOTTLENECK_COMPOSITE_RULE_UPDATE("bottleneck.composite_rule.update", ModuleScope.MODULE_BOTTLENECK),
    BOTTLENECK_COMPOSITE_RULE_DELETE("bottleneck.composite_rule.delete", ModuleScope.MODULE_BOTTLENECK),

    // Access (roles, capabilities, role assignments, rules)
    ACCESS_ROLE_VIEW("access.role.view", ModuleScope.MODULE_ACCESS),
    ACCESS_ROLE_MANAGE("access.role.manage", ModuleScope.MODULE_ACCESS),
    ACCESS_ASSIGNMENT_VIEW("access.assignment.view", ModuleScope.MODULE_ACCESS),
    ACCESS_ASSIGNMENT_MANAGE("access.assignment.manage", ModuleScope.MODULE_ACCESS),
    ACCESS_RULE_VIEW("access.rule.view", ModuleScope.MODULE_ACCESS),
    ACCESS_RULE_MANAGE("access.rule.manage", ModuleScope.MODULE_ACCESS),
    ACCESS_PERMISSION_CHECK("access.permission.check", ModuleScope.MODULE_ACCESS),

    // Organization / Team housekeeping (already enforced via @RequirePermission, previously missing from this catalog)
    ORGANIZATION_ARCHIVE("organization.archive", ModuleScope.ORGANIZATION),
    TEAM_ARCHIVE("team.archive", ModuleScope.TEAM),
    TEAM_GROUP_MANAGE("team_group.manage", ModuleScope.TEAM),

    // Audit
    AUDIT_VIEW("audit.view", ModuleScope.MODULE_AUDIT);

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