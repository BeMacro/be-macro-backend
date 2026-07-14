package com.bemacro.git.application.service;

import com.bemacro.datasource.model.enums.SCMType;

public final class ScmPlatformKeys {

    private ScmPlatformKeys() {
    }

    public static String toAdapterKey(SCMType scmType) {
        return toAdapterKey(scmType.name());
    }

    public static String toAdapterKey(String platform) {
        if (platform == null) {
            return null;
        }
        return switch (platform.toUpperCase()) {
            case "AZURE_DEVOPS" -> "azure";
            default -> platform.toLowerCase();
        };
    }
}