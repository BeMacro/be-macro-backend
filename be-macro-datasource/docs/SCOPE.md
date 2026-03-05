# be-macro-datasource - Module Scope

## Purpose
Datasource management — CRUD operations for external data source connections (SCM, specification, CI/CD platforms).
Also hosts all Flyway database migrations for the entire project.

## What This Module Does
- Manages datasource entities (create, read, update, delete)
- Handles connection testing and validation
- Routes operations to the correct integration adapter via `IntegrationAdapterRegistry`
- Hosts ALL Flyway migrations in `src/main/resources/db/migration/`
- Provides `DatasourceControllerAdvice` for datasource-specific error handling
- Publishes `DatasourceHistoryEvent` for async processing

## What This Module Does NOT Do
- Does NOT contain integration implementations (those are in `be-macro-integration-*` modules)
- Does NOT contain analysis logic (git, specification, DORA)
- Does NOT define shared DTOs (those are in `be-macro-datasource-model`)

## Key Rule
- ALL Flyway migrations live in this module, not per-module. Current latest: V31.
