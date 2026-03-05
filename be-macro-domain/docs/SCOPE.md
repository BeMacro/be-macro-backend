# be-macro-domain - Module Scope

## Purpose
Shared domain base classes for JPA entities and common value objects.
Provides the foundation that all domain entities in business modules extend.

## What This Module Does
- Provides `BaseEntity` abstract class (UUID id, equals/hashCode)
- Provides `AuditableEntity` (extends BaseEntity + createdAt, lastModifiedAt, version)
- Provides `SoftDeletableEntity` (extends AuditableEntity + deletedAt, isDeleted)
- Provides `JpaAuditingConfig` for Spring Data JPA auditing setup
- Provides `WorkItemSource` entity and `WorkItemSourceRepository`
- Provides `Url` value object

## What This Module Does NOT Do
- Does NOT contain module-specific entities (e.g., `Commit`, `PullRequest` belong in `be-macro-git`)
- Does NOT contain module-specific repositories
- Does NOT contain business logic or services
- Does NOT contain JPA entity mappings for specific tables (those live in each module's `infrastructure/adapter/persistence/entity/`)

## Dependencies
- `be-macro-exception`
- `spring-boot-starter-data-jpa`

## Package Structure

```
com.bemacro.domain/
├── config/
│   └── JpaAuditingConfig.java
├── entity/
│   ├── BaseEntity.java
│   ├── AuditableEntity.java
│   ├── SoftDeletableEntity.java
│   └── WorkItemSource.java
├── repository/
│   └── WorkItemSourceRepository.java
└── valueobject/
    └── Url.java
```

## Rules
1. All JPA entities in business modules must extend `BaseEntity`, `AuditableEntity`, or `SoftDeletableEntity`
2. Never define your own `id`, `createdAt`, `lastModifiedAt`, or `version` fields — inherit them
3. Domain entities in this module are cross-cutting concerns only; module-specific entities stay in their own modules
