package com.bemacro.common.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@DisplayName("be-macro-common architecture rules")
@AnalyzeClasses(packages = "com.bemacro.common", importOptions = ImportOption.DoNotIncludeTests.class)
class CommonModuleArchitectureTest {

    static final String COMMON_MODULE_PACKAGE = "com.bemacro.common..";
    static final String GIT_MODULE_PACKAGE = "com.bemacro.git..";
    static final String DORA_MODULE_PACKAGE = "com.bemacro.dora..";
    static final String DATASOURCE_MODULE_PACKAGE = "com.bemacro.datasource..";
    static final String SPECIFICATION_MODULE_PACKAGE = "com.bemacro.specification..";
    static final String WIDGET_MODULE_PACKAGE = "com.bemacro.widget..";
    static final String ORGANIZATION_MODULE_PACKAGE = "com.bemacro.organization..";
    static final String BOTTLENECK_MODULE_PACKAGE = "com.bemacro.bottleneck..";
    static final String SCHEDULER_MODULE_PACKAGE = "com.bemacro.scheduler..";
    static final String QUERY_MODULE_PACKAGE = "com.bemacro.query..";
    static final String SETTINGS_MODULE_PACKAGE = "com.bemacro.settings..";

    /**
     * Modular monolith direction: common is the shared kernel consumed by feature
     * modules, never the other way around.
     */
    @ArchTest
    static final ArchRule COMMON_SHOULD_NOT_DEPEND_ON_FEATURE_MODULES =
            noClasses()
                    .that()
                    .resideInAPackage(COMMON_MODULE_PACKAGE)
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            GIT_MODULE_PACKAGE,
                            DORA_MODULE_PACKAGE,
                            DATASOURCE_MODULE_PACKAGE,
                            SPECIFICATION_MODULE_PACKAGE,
                            WIDGET_MODULE_PACKAGE,
                            ORGANIZATION_MODULE_PACKAGE,
                            BOTTLENECK_MODULE_PACKAGE,
                            SCHEDULER_MODULE_PACKAGE,
                            QUERY_MODULE_PACKAGE,
                            SETTINGS_MODULE_PACKAGE)
                    .allowEmptyShould(true);
}
