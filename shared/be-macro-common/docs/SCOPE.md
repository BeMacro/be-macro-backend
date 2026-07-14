# be-macro-common - Module Scope

## Purpose
Shared utilities, response wrappers, and filter/pagination infrastructure used across all modules.

## What This Module Does
- Provides `ApiResponse<T>` wrapper for consistent HTTP success responses
- Provides `PageResponse<T>` wrapper for paginated responses (wraps Spring `Page<T>`)
- Provides `BaseFilterRequest` abstract class for standardized filter/pagination/sort requests
- Provides `SpecificationBuilder` for dynamic JPA Specification construction
- Provides `TimeUtils` for timestamp parsing utilities

## What This Module Does NOT Do
- Does NOT contain exception handling (that's `be-macro-exception`)
- Does NOT contain domain entities (that's `be-macro-domain`)
- Does NOT contain module-specific DTOs or services
- Does NOT contain widget framework code (that's `be-macro-widget`)

## Dependencies
- `be-macro-exception`

## Package Structure

```
com.bemacro.common/
├── filter/
│   ├── BaseFilterRequest.java      (abstract pageable filter)
│   └── SpecificationBuilder.java   (dynamic JPA query builder)
├── model/
│   ├── ApiResponse.java            (success response wrapper)
│   └── PageResponse.java           (paginated response wrapper)
└── util/
    └── TimeUtils.java              (timestamp parsing)
```

## Rules
1. Never return raw Spring `Page<T>` from controllers — always wrap with `PageResponse.from(page)`
2. All success responses use `ApiResponse.success(data)`
3. Filter requests extend `BaseFilterRequest` and use `toPageable()` for pagination
