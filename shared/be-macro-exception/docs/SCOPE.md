# be-macro-exception - Module Scope

## Purpose
Centralized exception hierarchy, assertion utilities, and error response contracts.
Every module depends on this — it is the foundation of error handling across the entire project.

## What This Module Does
- Defines `BeMacroException` abstract base class (all exceptions derive from this)
- Provides typed exception classes: `ValidationException` (400), `BusinessException`, `ResourceNotFoundException` (404), `UnauthorizedException` (401), `ForbiddenException` (403), `ConflictException` (409), `InternalServerException` (500)
- Provides `Assert` utility class for declarative validation (replaces raw null checks, if-throw patterns)
- Defines `ErrorCode` enum for standardized error codes
- Defines `ErrorCodeProvider` interface for module-specific error code enums
- Provides `ExceptionFactory` for dynamic exception creation from ErrorCode
- Provides `BaseControllerAdvice` for consistent HTTP error response formatting
- Defines error response DTOs: `ErrorDetails`, `ValidationError`

## What This Module Does NOT Do
- Does NOT contain module-specific exception subclasses (e.g., `GitException` belongs in `be-macro-git`)
- Does NOT contain module-specific error codes (modules define their own via `ErrorCodeProvider`)
- Does NOT contain business logic or domain rules
- Does NOT handle logging strategy (each module configures its own)

## Dependencies
- `spring-boot-starter-web` - for `@RestControllerAdvice`, `ResponseEntity`, `HttpStatus`
- `commons-lang3` - for `StringUtils`
- `commons-collections4` - for `CollectionUtils`, `MapUtils`

## Package Structure

```
com.bemacro.exception/
├── BeMacroException.java          (abstract base)
├── ValidationException.java       (400)
├── BusinessException.java         (varies)
├── ResourceNotFoundException.java (404)
├── UnauthorizedException.java     (401)
├── ForbiddenException.java        (403)
├── ConflictException.java         (409)
├── InternalServerException.java   (500)
├── ErrorCode.java                 (enum)
├── ErrorCodeProvider.java         (interface for module-specific codes)
├── ExceptionFactory.java          (dynamic exception creation)
├── Assert.java                    (declarative validation)
├── handler/
│   └── BaseControllerAdvice.java  (global exception → HTTP response)
└── response/
    ├── ErrorDetails.java          (error response DTO)
    └── ValidationError.java       (field-level validation error)
```

## Rules
1. **Raw Java exceptions are forbidden** — never throw `RuntimeException`, `IllegalArgumentException`, `NullPointerException` directly
2. **Always use `Assert`** for validation instead of if-throw patterns
3. Module-specific exceptions must extend `BeMacroException` and live in their own module
4. Module-specific error codes implement `ErrorCodeProvider` interface
5. All controllers should extend or use `BaseControllerAdvice` for consistent error responses
