# be-macro-integration-core - Module Scope

## Purpose
Core abstraction layer for external system integrations (SCM, CI/CD, Specification platforms).
Defines port interfaces, abstract service classes, shared DTOs, and HTTP infrastructure.

## What This Module Does
- Defines port interfaces: `IntegrationScmPort`, `IntegrationCicdPort`, `IntegrationSpecificationPort`, `IntegrationPort` (base), `DatasourceIntegrationPort`
- Provides abstract services: `AbstractScmIntegrationService`, `AbstractCicdIntegrationService`
- Provides query services: `ScmIntegrationQueryService`, `CicdIntegrationQueryService`, `SpecificationIntegrationQueryService`
- Provides HTTP infrastructure: `IntegrationHttpClient`, `JsonResponseParser`
- Provides shared presentation models (DTOs): `RepositoryResponse`, `PullRequestResponse`, `ReviewResponse`, `OrganizationResponse`, `DeploymentResponse`, `PipelineRunResponse`, `WorkItem`, `Board`, `Sprint`, etc.
- Defines `IntegrationException` and `IntegrationErrorCode`
- Provides `IntegrationControllerAdvice` for integration-specific error handling
- Provides REST controllers: `ScmIntegrationController`, `SpecificationIntegrationController`

## What This Module Does NOT Do
- Does NOT contain platform-specific implementations (GitHub, GitLab, Bitbucket, Jira, Jenkins — each has its own module)
- Does NOT store data — no JPA entities or repositories
- Does NOT contain analysis or business logic

## Dependencies
- `be-macro-exception`
- `be-macro-common`
- `be-macro-datasource-model`
- `spring-boot-starter-web`

## Package Structure (Hexagonal)

```
com.bemacro.integration.core/
├── application/
│   ├── port/output/                 Port interfaces (IntegrationScmPort, IntegrationCicdPort, etc.)
│   └── service/                     Abstract services, query services, exception helper
├── domain/
│   └── exception/                   IntegrationException, IntegrationErrorCode
├── infrastructure/
│   ├── http/                        IntegrationHttpClient
│   └── parser/                      JsonResponseParser
└── presentation/
    ├── advice/                      IntegrationControllerAdvice
    ├── controller/                  ScmIntegrationController, SpecificationIntegrationController
    └── model/                       Shared DTOs (RepositoryResponse, PullRequestResponse, etc.)
        ├── cicd/                    DeploymentResponse, PipelineRunResponse, etc.
        ├── scm/                     WorkItemPayload
        └── specification/           Board, WorkItem, Sprint, etc.
```

## Rules
1. Platform-specific adapters (GitHub, GitLab, etc.) implement the port interfaces defined here
2. Never import platform-specific modules from this module — dependency flows one way
3. All external HTTP calls go through `IntegrationHttpClient`
4. Shared DTOs in `presentation/model/` are the contract between integration modules and consumers
