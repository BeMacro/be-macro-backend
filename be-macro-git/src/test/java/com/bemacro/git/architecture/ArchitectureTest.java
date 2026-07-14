package com.bemacro.git.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.DisplayName;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@DisplayName("be-macro-git architecture rules")
@AnalyzeClasses(packages = "com.bemacro.git", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    static final String JGIT_ADAPTER_PACKAGE = "com.bemacro.git.infrastructure.adapter.jgit..";
    static final String JGIT_LIBRARY_PACKAGE = "org.eclipse.jgit..";
    static final String DOMAIN_PACKAGE = "com.bemacro.git.domain..";
    static final String APPLICATION_PACKAGE = "com.bemacro.git.application..";
    static final String INFRASTRUCTURE_ADAPTER_PACKAGE = "com.bemacro.git.infrastructure.adapter..";
    static final String INFRASTRUCTURE_SCHEDULER_PACKAGE = "com.bemacro.git.infrastructure.scheduler..";
    static final String PRESENTATION_PACKAGE = "com.bemacro.git.presentation..";
    static final String CONTROLLER_PACKAGE = "com.bemacro.git.presentation.controller..";
    static final String REPOSITORY_PACKAGE = "com.bemacro.git.infrastructure.adapter.persistence.repository..";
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
     * JGit usage is confined to the infrastructure adapter package — no other
     * package should depend on org.eclipse.jgit classes.
     */
    @ArchTest
    static final ArchRule JGIT_SHOULD_NOT_LEAK_OUTSIDE_INFRASTRUCTURE_PACKAGE =
            noClasses()
                    .that()
                    .resideOutsideOfPackage(JGIT_ADAPTER_PACKAGE)
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage(JGIT_LIBRARY_PACKAGE)
                    .allowEmptyShould(true);

    /**
     * Hexagonal layer rule: domain must stay free of dependencies on application,
     * infrastructure, or presentation layers.
     */
    @ArchTest
    static final ArchRule DOMAIN_SHOULD_NOT_DEPEND_ON_OUTER_LAYERS =
            noClasses()
                    .that()
                    .resideInAPackage(DOMAIN_PACKAGE)
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            APPLICATION_PACKAGE,
                            INFRASTRUCTURE_ADAPTER_PACKAGE,
                            INFRASTRUCTURE_SCHEDULER_PACKAGE,
                            PRESENTATION_PACKAGE)
                    .allowEmptyShould(true);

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

    /**
     * Controllers must go through application services and ports — no direct
     * access to JPA repositories.
     */
    @ArchTest
    static final ArchRule CONTROLLERS_SHOULD_NOT_ACCESS_REPOSITORIES_DIRECTLY =
            noClasses()
                    .that()
                    .resideInAPackage(CONTROLLER_PACKAGE)
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage(REPOSITORY_PACKAGE)
                    .allowEmptyShould(true);

    /**
     * Application layer across ALL modules must be Spring Data-free.
     * Spring Data types are confined to infrastructure adapters.
     */
    @ArchTest
    static final ArchRule APPLICATION_SHOULD_NOT_DEPEND_ON_SPRING_DATA =
            noClasses()
                    .that()
                    .resideInAnyPackage(
                            APPLICATION_PACKAGE,
                            "com.bemacro.organization.application..",
                            "com.bemacro.datasource.application..",
                            "com.bemacro.widgetexport.application..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.springframework.data.domain.Pageable",
                            "org.springframework.data.domain.Page",
                            "org.springframework.data.domain.PageRequest",
                            "org.springframework.data.domain.PageImpl",
                            "org.springframework.data.domain.Sort")
                    .allowEmptyShould(true);

    /**
     * Domain layer must be Spring Data-free (pure Java).
     * Note: Some domain entities currently have jakarta.persistence annotations
     * (architectural debt) — this rule only blocks Spring Data types.
     */
    @ArchTest
    static final ArchRule DOMAIN_SHOULD_NOT_DEPEND_ON_SPRING_DATA =
            noClasses()
                    .that()
                    .resideInAPackage(DOMAIN_PACKAGE)
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.springframework.data.domain..",
                            "org.springframework.data.jpa..")
                    .allowEmptyShould(true);
}
