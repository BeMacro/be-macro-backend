# be-macro-datasource-model - Module Scope

## Purpose
Shared DTOs, enums, and request/response contracts for the datasource module.
Used by multiple modules that need datasource types without depending on the full datasource module.

## What This Module Does
- Defines `IntegrationCategory` enum (SCM, SPECIFICATION, CICD)
- Defines `SCMType` enum and other datasource-related enums
- Provides shared request/response DTOs for datasource operations
- Provides `DatasourceResponse` and related models

## What This Module Does NOT Do
- Does NOT contain JPA entities or repositories (those are in `be-macro-datasource`)
- Does NOT contain business logic or services
- Does NOT contain Flyway migrations
