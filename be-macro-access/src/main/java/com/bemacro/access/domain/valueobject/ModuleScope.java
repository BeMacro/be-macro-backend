package com.bemacro.access.domain.valueobject;

public enum ModuleScope {
    ORGANIZATION,
    TEAM,
    PROJECT,
    REPOSITORY,
    PIPELINE,
    WORK_ITEM,
    MODULE_DORA,
    MODULE_BOTTLENECK,
    MODULE_GIT,
    MODULE_SPECIFICATION,
    MODULE_WIDGET,
    MODULE_SETTINGS,
    MODULE_INTEGRATION,
    MODULE_DATASOURCE,
    MODULE_ACCESS,
    MODULE_AUDIT;

    public static ModuleScope fromModuleType(String moduleType) {
        if (moduleType == null) return null;
        return switch (moduleType.toLowerCase()) {
            case "dora" -> MODULE_DORA;
            case "bottleneck" -> MODULE_BOTTLENECK;
            case "git" -> MODULE_GIT;
            case "specification" -> MODULE_SPECIFICATION;
            case "widget" -> MODULE_WIDGET;
            case "settings" -> MODULE_SETTINGS;
            case "integration" -> MODULE_INTEGRATION;
            case "datasource" -> MODULE_DATASOURCE;
            case "organization" -> ORGANIZATION;
            case "team" -> TEAM;
            case "access" -> MODULE_ACCESS;
            case "audit" -> MODULE_AUDIT;
            default -> null;
        };
    }
}