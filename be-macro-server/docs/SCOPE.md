# be-macro-server - Module Scope

## Purpose
Spring Boot application entry point. Assembles all modules into a runnable application.

## What This Module Does
- Contains `@SpringBootApplication` main class
- Configures component scanning across all modules
- Provides application-level configuration (CORS, security, etc.)
- Aggregates all module dependencies for runtime

## What This Module Does NOT Do
- Does NOT contain business logic
- Does NOT contain domain entities
- Does NOT contain widget providers or services
- Should contain minimal code — orchestration only

## Dependencies
- All business modules (git, specification, dora, bottleneck-core)
- All integration modules
- Datasource, organization, settings
