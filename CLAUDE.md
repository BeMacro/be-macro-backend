# Be-Macro Backend - Development Guidelines

> **Author:** M.K. | Applies to ALL modules

---

# Workflow Orchestration

## 1. Plan Mode Default

- Enter plan mode for ANY non-trivial task (3+ steps or architectural decisions)
- If something goes sideways, STOP and re-plan immediately — don't keep pushing
- Use plan mode for verification steps, not just building
- Write detailed specs upfront to reduce ambiguity

## 2. Subagent Strategy

- Use subagents liberally to keep main context window clean
- Offload research, exploration, and parallel analysis to subagents
- For complex problems, throw more compute at it via subagents
- One task per subagent for focused execution

## 3. Self-Improvement Loop

- After ANY correction from the user: update `tasks/lessons.md` with the pattern
- Write rules for yourself that prevent the same mistake
- Ruthlessly iterate on these lessons until mistake rate drops
- Review lessons at session start for relevant project

## 4. Verification Before Done

- Never mark a task complete without proving it works
- Diff behavior between main and your changes when relevant
- Ask yourself: "Would a staff engineer approve this?"
- Run tests, check logs, demonstrate correctness

## 5. Demand Elegance (Balanced)

- For non-trivial changes: pause and ask "is there a more elegant way?"
- If a fix feels hacky: "Knowing everything I know now, implement the elegant solution"
- Skip this for simple, obvious fixes — don't over-engineer
- Challenge your own work before presenting it

## 6. Autonomous Bug Fixing

- When given a bug report: just fix it. Don't ask for hand-holding
- Point at logs, errors, failing tests — then resolve them
- Zero context switching required from the user
- Go fix failing CI tests without being told how

---

# Task Management

1. **Plan First**: Write plan to `tasks/todo.md` with checkable items
2. **Verify Plan**: Check in before starting implementation
3. **Track Progress**: Mark items complete as you go
4. **Explain Changes**: High-level summary at each step
5. **Document Results**: Add review section to `tasks/todo.md`
6. **Capture Lessons**: Update `tasks/lessons.md` after corrections

---

# Core Principles

- **Simplicity First**: Make every change as simple as possible. Impact minimal code.
- **No Laziness**: Find root causes. No temporary fixes. Senior developer standards.
- **Minimal Impact**: Changes should only touch what's necessary. Avoid introducing bugs.

---

# Commit Standards

## Format

```
<prefix>(<scope>): <message>
```

- **Language**: Commit messages MUST be in English — always.
- **Prefix**: Describes the type of change
- **Scope**: The specific domain/module being changed (NOT "ui" or "client" — use the actual business domain)
- **Message**: Short, clear description of what changed

## Prefixes

| Prefix     | Usage                                      |
|------------|--------------------------------------------|
| `feat`     | New feature or capability                  |
| `fix`      | Bug fix                                    |
| `refactor` | Code restructuring without behavior change |
| `chore`    | Build, config, dependency updates          |
| `docs`     | Documentation only                         |
| `test`     | Adding or updating tests                   |
| `perf`     | Performance improvement                    |
| `style`    | Formatting, whitespace (no logic change)   |

## Scope Rules

- Scope = the business domain or module you are working in
- Use the module/domain name directly: `git`, `dora`, `specification`, `widget`, `bottleneck`, `integration`, `organization`, `settings`, `datasource`, etc.
- For cross-cutting changes spanning multiple modules, use the primary affected domain
- **NEVER** use generic scopes like `ui`, `client`, `backend`, `server`, `api`

## Examples

```
feat(dora): add deployment frequency trend chart widget
fix(git): resolve null pointer in commit analysis service
refactor(specification): extract cycle time calculation to dedicated service
chore(datasource): add V32 migration for deployment environment table
test(widget): add unit tests for BaseWidgetProvider pagination
feat(bottleneck): implement high-churn file detection provider
fix(integration-github): handle rate limit errors in PR sync
```

---

# DRY — Shared Module Usage Rules

**Before writing ANY new utility, base class, or helper — STOP and check the shared modules below.**
**If something already exists, USE IT. Never duplicate. Never reinvent.**

## Mandatory Shared Module Map

| Need | Module | Key Classes |
|------|--------|-------------|
| Widget development | `be-macro-widget` | `BaseWidgetProvider`, `WidgetProvider`, `WidgetService`, `WidgetController` |
| Widget responses | `be-macro-widget` | `ScorecardWidgetData`, `ChartWidgetData`, `TableWidgetData`, `CardListWidgetData` |
| Widget requests | `be-macro-widget` | `WidgetRequest`, `PageCriteria`, `SortCriteria`, `SearchCriteria` |
| Bottleneck detection | `be-macro-bottleneck-core` | `AbstractBottleneckWidgetProvider`, `BottleneckMetricPort`, `RuleEvaluationService` |
| Statistics (mean, median, percentile) | `be-macro-statistics` | `StatisticsCalculator` |
| Trend calculation | `be-macro-statistics` | `StatisticsCalculator.calculateTrend()`, `TrendDirection` |
| Date range / UTC conversion | `be-macro-widget` (BaseWidgetProvider) | `DateUtils`, `DateRange` |
| API responses | `be-macro-common` | `ApiResponse`, `PageResponse` |
| Filter/pagination requests | `be-macro-common` | `BaseFilterRequest`, `SpecificationBuilder` |
| Timestamp parsing | `be-macro-common` | `TimeUtils` |
| Exception handling | `be-macro-exception` | `BeMacroException`, `ErrorCode`, `Assert`, `BaseControllerAdvice` |
| Entity base classes | `be-macro-domain` | `BaseEntity`, `AuditableEntity`, `SoftDeletableEntity` |
| Integration with external systems | `be-macro-integration-core` | `IntegrationScmPort`, `IntegrationCicdPort`, `AbstractScmIntegrationService` |
| Datasource models | `be-macro-datasource-model` | `IntegrationCategory`, `SCMType`, `DatasourceResponse` |

## Rules

1. **Widget geliştirirken** `be-macro-widget` modülündeki base class'ları extend et. Kendi `WidgetProvider` veya response tipin oluşturma.
2. **Bottleneck rule yazarken** `be-macro-bottleneck-core` modülündeki `BottleneckMetricPort` ve `RuleEvaluationService` kullan. Kendi rule engine'ini yazma.
3. **Mean, median, percentile hesaplarken** `be-macro-statistics` → `StatisticsCalculator` kullan. Kendi math utility class'ın oluşturma.
4. **Tarih aralığı / UTC dönüşümü** için `be-macro-widget` (BaseWidgetProvider) → `DateUtils` kullan. `toStartOfDayUtc()`, `toEndOfDayUtc()` zaten var.
5. **API response wrapper** lazımsa `be-macro-common` → `ApiResponse`, `PageResponse` kullan. Kendi wrapper'ını yazma.
6. **Pagination / sort** için `BaseFilterRequest.toPageable()` kullan. Manuel `Pageable.of()` çağrısı yapma.
7. **Exception fırlatırken** `be-macro-exception` modülündeki tipleri kullan (`BusinessException`, `ResourceNotFoundException`, vb.). Generic `RuntimeException` fırlatma.
8. **JPA entity oluştururken** `be-macro-domain` → `BaseEntity` veya `AuditableEntity` extend et. Kendi `id`, `createdAt`, `version` field'larını oluşturma.
9. **Yeni bir shared utility yazmadan önce** mevcut modülleri araştır. Eğer gerçekten yoksa ve birden fazla modülde kullanılacaksa, uygun shared modüle ekle.

## Pre-Flight Checklist (Before Writing Code)

```
[ ] Does this utility/pattern already exist in a shared module?
[ ] Am I extending the correct base class? (BaseWidgetProvider, BaseEntity, etc.)
[ ] Am I using the correct response type? (ScorecardWidgetData, ChartWidgetData, etc.)
[ ] Am I using StatisticsCalculator instead of writing my own math?
[ ] Am I using DateUtils instead of writing my own date conversions?
[ ] Am I using the exception framework instead of raw exceptions?
```

---

# Hexagonal Architecture — Layer Rules

Every business module (git, dora, specification, bottleneck-core) follows **Hexagonal Architecture (Ports & Adapters)** with 4 layers.

## Layer Structure

```
com.bemacro.{module}/
├── presentation/          # HTTP adapters (inbound)
│   ├── controller/        # REST controllers
│   ├── request/           # Request DTOs (extends WidgetRequest, etc.)
│   ├── dto/               # Response DTOs for HTTP
│   └── advice/            # @ControllerAdvice exception handlers
│
├── application/           # Business logic orchestration
│   ├── port/
│   │   ├── input/         # Inbound use-case interfaces (commands)
│   │   └── output/        # Outbound port interfaces (repositories, external calls)
│   ├── service/           # Application services (orchestrators)
│   │   ├── widget/        # Widget providers (@Component, extends BaseWidgetProvider)
│   │   └── bottleneck/    # Bottleneck-specific services (if applicable)
│   └── dto/               # Application-level DTOs
│
├── domain/                # Pure business logic — ZERO framework dependencies
│   ├── entity/            # Domain entities (aggregates, NOT JPA entities)
│   ├── valueobject/       # Immutable value objects (enums, constants, metrics)
│   ├── exception/         # Domain-specific exceptions
│   ├── port/output/       # Domain-owned repository ports (optional)
│   └── query/             # Filter/criteria builders
│
└── infrastructure/        # Technical adapters (outbound)
    ├── adapter/
    │   ├── persistence/   # JPA data access
    │   │   ├── entity/    # JPA entities (@Entity, @Table — DB schema)
    │   │   ├── repository/# Spring Data JPA repositories
    │   │   ├── adapter/   # Port implementations (DomainRepo → JpaRepo)
    │   │   ├── mapper/    # JPA Entity ↔ Domain Entity mappers
    │   │   └── specification/ # JPA Specification builders (dynamic queries)
    │   ├── bottleneck/    # Bottleneck port implementations (if applicable)
    │   └── web/           # Additional HTTP adapters (CRUD controllers, DTOs)
    ├── config/            # Spring @Configuration beans
    ├── scheduler/         # Scheduled jobs
    └── bootstrap/         # Application startup initializers
```

## Dependency Direction — STRICT RULES

```
Presentation → Application → Domain ← Infrastructure
```

### What each layer CAN and CANNOT do:

**PRESENTATION (Controllers)**
- CAN: Call application services, use request/response DTOs
- CANNOT: Import infrastructure classes, access JPA repositories, access domain entities directly for persistence
- CANNOT: Contain business logic — controllers are THIN, delegate everything to services

**APPLICATION (Services, Widget Providers)**
- CAN: Use domain entities/value objects, call output port interfaces, orchestrate business flows
- CANNOT: Import infrastructure classes directly (no JPA repos, no JPA entities)
- CANNOT: Import Spring Data classes (Pageable, Page, etc.) — use port abstractions
- Widget providers live here — they extend `BaseWidgetProvider` and are `@Component`

**DOMAIN (Entities, Value Objects)**
- CAN: Define business rules, value objects, port interfaces
- CANNOT: Import from ANY other layer (application, infrastructure, presentation)
- CANNOT: Have Spring, JPA, or framework annotations (exception: Lombok is OK)
- This layer is PURE Java — fully isolated and testable

**INFRASTRUCTURE (Adapters, JPA, Config)**
- CAN: Implement application/domain port interfaces, use JPA, use Spring
- CAN: Import from application and domain layers
- CANNOT: Be imported by application or domain layers
- JPA entities live HERE (not in domain) — they are separate from domain entities

## Architectural Boundaries — NEVER CROSS

| Violation | Why It's Wrong | Correct Approach |
|-----------|---------------|------------------|
| Controller → JPA Repository | Presentation bypasses all layers | Controller → Service → Port → Adapter → JPA |
| Controller → Domain Entity for DB write | No orchestration, no validation | Controller → Service (validates) → Port |
| Service → JPA Repository directly | Couples application to persistence tech | Service → Output Port (interface) → Adapter implements |
| Domain imports Spring/JPA | Pollutes pure business logic | Keep domain clean; persistence is infrastructure's job |
| Widget provider queries DB directly | Bypasses port abstraction | Use injected repositories through port interfaces |
| Business logic in Controller | Violates SRP, untestable | Move all logic to Application Service |
| Business logic in Infrastructure | Adapters should only translate/delegate | Move logic to Application Service |

## Pattern Reference — How Modules Implement This

### Repository Pattern (Port → Adapter → JPA)

```
domain/port/output/CommitRepository.java        ← Interface (port)
infrastructure/adapter/persistence/adapter/CommitRepositoryAdapter.java  ← Implements port
infrastructure/adapter/persistence/repository/CommitJpaRepository.java   ← Spring Data JPA
infrastructure/adapter/persistence/entity/CommitJpaEntity.java           ← JPA entity
infrastructure/adapter/persistence/mapper/CommitDataAccessMapper.java    ← Domain ↔ JPA mapper
```

### Widget Provider Pattern

```
application/service/widget/AbstractXxxWidgetProvider.java  ← Module base (extends BaseWidgetProvider)
application/service/widget/commits/CommitListWidgetProvider.java  ← Concrete @Component
```

- Providers are `@Component` beans, auto-discovered by `WidgetRegistry`
- Each provider: `getData(R request)` → returns `WidgetData` subtype
- Use `getDetailData(R request)` for drill-down tables

### Bottleneck Integration Pattern

```
infrastructure/adapter/bottleneck/XxxBottleneckWidgetDataAdapter.java  ← Implements BottleneckWidgetDataPort
infrastructure/adapter/bottleneck/XxxBottleneckDefinitionProvider.java ← Implements BottleneckDefinitionProvider
infrastructure/adapter/bottleneck/provider/                            ← Rule-specific providers
```

### Cross-Module Communication

- Modules NEVER import each other directly
- Use **ports** for cross-module data access
- Example: DORA → Git data via `DevelopmentAnalysisQueryPort` (native SQL, no git module import)
- Example: Bottleneck widgets → module data via `BottleneckWidgetDataPort`

## Checklist — Before Adding Code to ANY Layer

```
[ ] Is this class in the correct layer?
[ ] Does the dependency direction flow correctly? (Presentation → Application → Domain ← Infrastructure)
[ ] Am I using a port interface instead of a concrete implementation?
[ ] Is business logic in the Application layer (NOT in Controller or Infrastructure)?
[ ] Are my JPA entities in infrastructure/adapter/persistence/entity/ (NOT in domain)?
[ ] Is my domain layer free of Spring/JPA annotations?
[ ] Am I following the existing module's package structure exactly?
```

---

# Null & Empty Check Standards

**ASLA `== null`, `!= null`, `.isEmpty()` gibi raw kontrol yazma. Projede standart utility'ler var — onları kullan.**

## Utility Hiyerarşisi

### 1. Business/Input Validation → `Assert` (be-macro-exception)

Servis katmanında validation için **her zaman** custom Assert sınıfını kullan:

```java
// Input validation (throws ValidationException)
Assert.validateNotNull(request.getAnalysisId(), "error.analysisIdRequired");

// Business logic validation (throws BusinessException)
Assert.requireNotNull(entity, ErrorCode.NOT_FOUND, "error.entityNotFound");
Assert.requireState(isValid, ErrorCode.BAD_REQUEST, "error.invalidState");

// General assertions
Assert.notNull(value, ErrorCode.BAD_REQUEST, "error.key");
Assert.notBlank(str, ErrorCode.BAD_REQUEST, "error.key");
Assert.notEmpty(collection, ErrorCode.VALIDATION_ERROR, "error.key");
Assert.isTrue(condition, ErrorCode.VALIDATION_ERROR, "error.key");
```

### 2. String Checks → `StringUtils` (Apache Commons Lang3)

```java
import org.apache.commons.lang3.StringUtils;

// DOGRU
if (StringUtils.isBlank(url)) { ... }
if (StringUtils.isNotBlank(name)) { ... }
if (StringUtils.isEmpty(value)) { ... }

// YANLIS — asla yapma
if (url == null || url.isEmpty()) { ... }
if (name != null && !name.trim().isEmpty()) { ... }
```

### 3. Collection Checks → `CollectionUtils` (Apache Commons Collections4)

```java
import org.apache.commons.collections4.CollectionUtils;

// DOGRU
if (CollectionUtils.isEmpty(items)) { ... }
if (CollectionUtils.isNotEmpty(files)) { ... }

// YANLIS — asla yapma
if (items == null || items.isEmpty()) { ... }
if (files != null && !files.isEmpty()) { ... }
```

### 4. Map Checks → `MapUtils` (Apache Commons Collections4)

```java
import org.apache.commons.collections4.MapUtils;

// DOGRU
if (MapUtils.isEmpty(credentials)) { ... }
if (MapUtils.isNotEmpty(headers)) { ... }

// YANLIS — asla yapma
if (credentials == null || credentials.isEmpty()) { ... }
```

### 5. Stream Operations → `Objects::nonNull` (Java stdlib)

```java
// Stream filter'da null eleman temizlemek icin
items.stream()
     .filter(Objects::nonNull)
     .mapToDouble(Number::doubleValue)
```

### 6. Value Object Constructors → `Objects.requireNonNull` (Java stdlib)

```java
// SADECE record/value object constructor'larinda
public CommitSha {
    Objects.requireNonNull(value, "Commit SHA cannot be null");
}
```

## YASAK Listesi

| Yasak | Neden | Kullan |
|-------|-------|--------|
| `x == null` | Okunabilirlik ve null-safety | `Objects.isNull(x)` veya `Assert.notNull()` |
| `x != null` | Okunabilirlik | `Objects.nonNull(x)` veya uygun Utils metodu |
| `str == null \|\| str.isEmpty()` | Duplicate, boşluk kontrolü yok | `StringUtils.isBlank(str)` |
| `str != null && !str.isEmpty()` | Verbose, hata eğilimli | `StringUtils.isNotBlank(str)` |
| `list == null \|\| list.isEmpty()` | Null-safe değil | `CollectionUtils.isEmpty(list)` |
| `map == null \|\| map.isEmpty()` | Null-safe değil | `MapUtils.isEmpty(map)` |
| `throw new RuntimeException(...)` | Framework dışı | `throw new BusinessException(ErrorCode, msg)` |
| Spring `org.springframework.util.CollectionUtils` | Proje standardı Apache Commons | `org.apache.commons.collections4.CollectionUtils` |
| Spring `org.springframework.util.StringUtils` | Proje standardı Apache Commons | `org.apache.commons.lang3.StringUtils` |

## Import Standardı

```java
// String
import org.apache.commons.lang3.StringUtils;

// Collection & Map
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;

// Assertions (project custom)
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;

// Java stdlib (stream filter & value objects only)
import java.util.Objects;
```

---

# Response Standards

Tüm HTTP endpoint'leri tutarlı response yapısı kullanacak. Mevcut sınıflar: `ApiResponse`, `PageResponse`, `ErrorDetails`.

## Temel Sınıflar

```
be-macro-common   → ApiResponse<T>, PageResponse<T>, ResponseMetadata
be-macro-exception → ErrorDetails, ValidationError, BaseControllerAdvice
```

## Success Response Kuralları

### CRUD / Business Endpoint'leri → `ApiResponse<T>`

```java
// Tek kayıt dönüşü
@GetMapping("/{id}")
public ApiResponse<DatasourceResponse> getById(@PathVariable UUID id) {
    return ApiResponse.success(service.getById(id));
}

// Liste dönüşü
@GetMapping
public ApiResponse<List<DatasourceResponse>> getAll() {
    return ApiResponse.success(service.getAll());
}

// Create (201)
@PostMapping
@ResponseStatus(HttpStatus.CREATED)
public ApiResponse<DatasourceResponse> create(@Valid @RequestBody CreateRequest request) {
    return ApiResponse.success(service.create(request));
}

// Delete (204) — data yok
@DeleteMapping("/{id}")
public ResponseEntity<Void> delete(@PathVariable UUID id) {
    service.delete(id);
    return ResponseEntity.noContent().build();
}

// Action (side-effect, data yok) — 202 Accepted veya 200
@PostMapping("/{id}/sync")
public ResponseEntity<Void> triggerSync(@PathVariable UUID id) {
    service.triggerSync(id);
    return ResponseEntity.accepted().build();
}
```

### Paginated Endpoint'ler → `ApiResponse<PageResponse<T>>`

```java
@GetMapping("/history")
public ApiResponse<PageResponse<HistoryResponse>> getHistory(
        @Valid @ModelAttribute HistoryFilterRequest filter) {
    Page<HistoryResponse> page = service.getHistory(filter);
    return ApiResponse.success(PageResponse.from(page));
}
```

**ASLA** Spring Data `Page<T>` direkt dönme — her zaman `PageResponse.from(page)` ile wrap et.

### Widget Endpoint'leri → Raw `WidgetData`

Widget controller'ları ayrı bir pattern izler (WidgetController base class):

```java
// Widget data — ApiResponse ile SARMALAN MAZ
@PostMapping("/data")
public WidgetData getWidgetData(@Valid @RequestBody R request) { ... }

// Widget detail — ApiResponse ile SARMALANMAZ
@PostMapping("/details")
public TableWidgetData getWidgetDetails(@Valid @RequestBody R request) { ... }

// Widget metadata
@GetMapping
public List<WidgetMetadata> getAvailableWidgets() { ... }
```

Widget response'ları `WidgetData` subtype'ları olarak (ScorecardWidgetData, ChartWidgetData, TableWidgetData) döner. Bu pattern `WidgetController` abstract class tarafından zorunlu kılınır.

### File Download → `ResponseEntity<byte[]>`

```java
@GetMapping("/export")
public ResponseEntity<byte[]> export(...) {
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=...")
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body(bytes);
}
```

## Error Response Kuralları

### Error Format → `ErrorDetails`

Tüm hatalar `BaseControllerAdvice` tarafından yakalanır ve `ErrorDetails` formatında döner:

```json
{
  "code": "NOT_FOUND",
  "status": 404,
  "message": "Resource not found",
  "localizedMessage": "Kaynak bulunamadı",
  "timestamp": "2026-03-01T10:00:00Z",
  "path": "/api/v1/datasources/xxx",
  "details": {},
  "validationErrors": []
}
```

### Validation Error Format

```json
{
  "code": "VALIDATION_ERROR",
  "status": 400,
  "message": "Validation failed",
  "validationErrors": [
    {
      "field": "name",
      "message": "must not be blank",
      "localizedMessage": "Boş olamaz",
      "rejectedValue": ""
    }
  ]
}
```

### Exception Fırlatma

```java
// Resource bulunamadı (404)
throw new ResourceNotFoundException(ErrorCode.NOT_FOUND, "error.datasourceNotFound");

// İş kuralı ihlali (400)
throw new BusinessException(ErrorCode.BAD_REQUEST, "error.invalidState");

// Validation (400)
throw new ValidationException(ErrorCode.VALIDATION_ERROR, "error.fieldRequired");

// Conflict (409)
throw new ConflictException(ErrorCode.CONFLICT, "error.alreadyExists");
```

**ASLA** controller içinde try-catch yapıp manuel error response oluşturma — exception fırlat, `ControllerAdvice` halletsin.

## Özet Tablosu

| Senaryo | Return Type | HTTP Status |
|---------|-------------|-------------|
| Tek kayıt getir | `ApiResponse<T>` | 200 |
| Liste getir | `ApiResponse<List<T>>` | 200 |
| Paginated liste | `ApiResponse<PageResponse<T>>` | 200 |
| Kayıt oluştur | `ApiResponse<T>` | 201 |
| Kayıt güncelle | `ApiResponse<T>` | 200 |
| Kayıt sil | `ResponseEntity<Void>` | 204 |
| Action tetikle (sync, reset vb.) | `ResponseEntity<Void>` | 202 |
| Widget data | `WidgetData` (raw) | 200 |
| Widget detail | `TableWidgetData` (raw) | 200 |
| File download | `ResponseEntity<byte[]>` | 200 |
| Hata | `ErrorDetails` (via ControllerAdvice) | 4xx/5xx |

---

# Naming & Comments Standards

## Değişken İsimlendirme

**Kural: Açık, anlamlı, iş domain'ini yansıtan isimler. Kısaltma yasak.**

```java
// DOGRU — ne olduğu açık
double deploymentFrequencyPerDay;
List<Deployment> productionDeployments;
int inProgressCount;
double flowEfficiencyScore;
UUID developmentAnalysisId;

// YANLIS — kriptik, anlamsız
double freq;
List<Deployment> deps;
int cnt;
double score;     // neyin score'u?
UUID id;          // neyin id'si?
Object data;      // ne datası?
Object result;    // ne result'ı?
String tmp;
String val;
```

**Loop/Stream değişkenleri bile açıklayıcı olmalı:**

```java
// DOGRU
for (Deployment deployment : failedDeployments) { ... }
items.stream().filter(item -> item.isDefect()).collect(toList());

// YANLIS
for (Deployment d : failedDeployments) { ... }
items.stream().filter(i -> i.isDefect()).collect(toList());
```

**Tek istisna:** Geleneksel `i`, `j`, `k` index for-loop'larında kabul edilir.

## Method İsimlendirme

**Kural: Verb-first. Metodun ne yaptığı isimden anlaşılmalı.**

| Prefix | Kullanım | Örnek |
|--------|----------|-------|
| `calculate*` | Hesaplama/computation | `calculateMean()`, `calculateHealthScore()` |
| `fetch*` | Dış kaynak/DB'den veri çekme | `fetchItems()`, `fetchPullRequests()` |
| `find*` | Repository query | `findByAnalysisId()`, `findByCode()` |
| `get*` | Direkt erişim / getter | `getAnalysis()`, `getType()`, `getMetadata()` |
| `build*` | Obje/yapı oluşturma | `buildDetailTable()`, `buildCommitCriteria()` |
| `create*` | Yeni kayıt oluşturma | `createAnalysis()`, `createAuthHeaders()` |
| `apply*` | Mevcut veriye işlem uygulama | `applyFilters()`, `applySorting()`, `applyPagination()` |
| `is*` / `has*` | Boolean kontrol | `isDeleted()`, `hasOverrides()`, `isDetailRequest()` |
| `validate*` | Doğrulama | `validateRequest()`, `validateNotNull()` |
| `to*` | Dönüştürme | `toStartOfDayUtc()`, `toPageable()` |
| `extract*` | Veri çıkarma | `extractSetFromFilter()`, `extractAuthorEmails()` |

**Metod ismi ne yaptığını tam anlatmalı:**

```java
// DOGRU — ne yaptığı açık
calculateDeploymentFrequencyPerDay()
buildCommitDetailTable()
fetchItemsWithFilters()
applyPaginationToCommits()

// YANLIS — belirsiz, jenerik
process()
handle()
doWork()
getData()        // hangi data?
execute()
run()
```

## Class İsimlendirme

| Suffix | Kullanım | Örnek |
|--------|----------|-------|
| `*Service` | Business logic orchestrator | `DoraAnalysisService` |
| `*Provider` | Widget / data sağlayıcı | `DeploymentFrequencyScorecard` |
| `*Repository` | Data access port | `CommitRepository` |
| `*Adapter` | Port implementasyonu | `CommitRepositoryAdapter` |
| `*Calculator` | Hesaplama utility | `LeadTimeCalculator` |
| `*Controller` | REST controller | `SpecificationMetricsController` |
| `*Mapper` | Obje dönüştürücü | `CommitDataAccessMapper` |
| `*Port` | Hexagonal port interface | `CicdIntegrationPort` |
| `*Request` | Gelen HTTP request DTO | `CreateDoraAnalysisRequest` |
| `*Response` | Giden HTTP response DTO | `DoraAnalysisResponse` |
| `*Dto` | Transfer objesi | `BottleneckResultDto` |
| `*Data` | Widget response tipi | `ScorecardWidgetData` |
| `*Config` | Spring configuration | `JGitConfiguration` |
| `*Exception` | Custom exception | `GitException` |

## Boolean İsimlendirme

**Boolean field ve method'lar her zaman `is*`, `has*`, `should*`, `can*` prefix'i ile başlar:**

```java
// DOGRU
boolean isDraft;
boolean isDefect;
boolean isMergeCommit;
boolean hasComputedMetrics;
boolean hasMergeConflicts;

// YANLIS
boolean draft;        // is* prefix eksik
boolean defect;       // sıfat/isim — boolean mu belli değil
boolean computed;     // ne computed?
```

## Constant İsimlendirme

**Her zaman `UPPER_SNAKE_CASE`:**

```java
private static final String DONE_PHASE = "DONE";
private static final int PAGE_SIZE = 50;
private static final double WEIGHT_FLOW_EFFICIENCY = 0.25;
private static final DateTimeFormatter JIRA_DATE_FORMATTER = ...;
```

## Comment Kuralları

### Yorum YAZILMAMALI (yasak):

```java
// YANLIS — kodu tekrar eden yorumlar
int count = items.size(); // get the count of items
service.delete(id);       // delete the entity
return result;            // return the result
list.add(item);           // add item to list
```

```java
// YANLIS — getter/setter açıklamaları
/** Gets the name. */
public String getName() { ... }

/** Sets the id. */
public void setId(UUID id) { ... }
```

```java
// YANLIS — prompt/oluşturma geçmişi referansları
// Added after user request
// This was refactored from the old version
// Prompt'tan sonra bu kısım eklendi
```

### Yorum YAZILMALI (gerekli durumlar):

**1. Neden (WHY) açıklamaları — kod'dan anlaşılmayan iş kuralları:**

```java
// Each CHANGES_REQUESTED typically leads to another round
rounds += (int) changesRequestedCount;

// For health score, positive delta = IMPROVED (opposite of bottleneck counts)
BottleneckTrendDirection healthTrend;
```

**2. Karmaşık algoritma/formül açıklamaları:**

```java
/**
 * Calculates an overall board health score (0-100)
 * based on a weighted average of five key indicators:
 * Flow Efficiency, WIP Compliance, Defect Rate, First Time Pass, and Blocker-Free.
 */
```

**3. Section separator'lar (büyük class'larda):**

```java
// ==================== Detail Table Helpers ====================
// ==================== Filter Utilities ====================
```

**4. Public API / base class Javadoc'ları:**

```java
/**
 * Calculate health score as percentage of OK bottleneck types.
 * Health Score = (OK types / Total types) * 100
 *
 * @param triggeredTypeCodes Set of bottleneck type codes that are triggered
 * @param totalTypes Total number of possible bottleneck types
 * @return Health score result with percentage and counts
 */
public HealthScoreResult calculateHealthScore(...)
```

### Özet: Ne zaman yorum yaz?

| Durum | Yorum yaz? |
|-------|-----------|
| Kod kendini açıklıyor | HAYIR |
| Getter/setter | HAYIR |
| Basit CRUD işlem | HAYIR |
| Prompt/oluşturma geçmişi | HAYIR |
| Neden bu şekilde yapıldığı (WHY) | EVET |
| Karmaşık iş kuralı / formül | EVET |
| Public base class / utility API | EVET (Javadoc) |
| Section separator (büyük class) | EVET |
| Non-obvious workaround | EVET |

---

# Exception Handling — KRITIK

**Raw Java exception'lar (RuntimeException, IllegalArgumentException, IllegalStateException, NullPointerException) YASAKTIR.**
**Her exception BeMacroException hiyerarşisinden olmalı. Her hata Assert mekanizmasıyla kontrol edilmeli.**

## Exception Hiyerarşisi

```
BeMacroException (abstract — tüm hataların kökü)
├── ValidationException              → 400 (input validation)
├── BusinessException                → varies (iş kuralı ihlali)
├── ResourceNotFoundException        → 404
│   └── WidgetNotFoundException      → 404
├── UnauthorizedException            → 401
├── ForbiddenException               → 403
├── ConflictException                → 409
├── InternalServerException          → 500
├── DatasourceException              → varies (DatasourceErrorCode)
├── GitException                     → varies (GitErrorCode)
├── IntegrationException             → varies (IntegrationErrorCode)
├── OrganizationException            → varies (OrganizationErrorCode)
└── ExportException                  → varies (ExportErrorCode)
```

## Hangi Exception'ı Ne Zaman Kullan?

| Durum | Exception | Örnek |
|-------|-----------|-------|
| Input geçersiz (@Valid dışı) | `ValidationException` | Tarih aralığı mantıksız |
| İş kuralı ihlali | `BusinessException` | Analysis zaten RUNNING durumunda |
| Kaynak bulunamadı | `ResourceNotFoundException` | ID ile entity yok |
| Widget bulunamadı | `WidgetNotFoundException` | Widget type registry'de yok |
| Yetki yok | `ForbiddenException` | Kullanıcı bu org'a erişemez |
| Auth gerekli | `UnauthorizedException` | Token geçersiz |
| Çakışma | `ConflictException` | Aynı isimde kayıt var |
| Sunucu hatası | `InternalServerException` | Beklenmeyen durum |
| Modüle özel hata | Modül exception'ı | `GitException`, `DatasourceException`, vb. |

## Assert Mekanizması — HER ZAMAN KULLAN

### 1. Input Validation (Controller/Service girişinde)

`Assert.validate*()` → `ValidationException` fırlatır (400)

```java
Assert.validateNotNull(request.getAnalysisId(), "error.analysisIdRequired");
Assert.validateNotBlank(request.getName(), "error.nameRequired");
Assert.validateNotEmpty(request.getItems(), "error.itemsRequired");
Assert.validateState(startDate.isBefore(endDate), "error.invalidDateRange");
```

### 2. Business Logic Validation (Servis katmanında)

`Assert.require*()` → `BusinessException` fırlatır

```java
Assert.requireNotNull(analysis, ErrorCode.NOT_FOUND, "error.analysisNotFound");
Assert.requireState(analysis.isActive(), ErrorCode.BAD_REQUEST, "error.analysisNotActive");
Assert.requireNotEmpty(deployments, ErrorCode.BAD_REQUEST, "error.noDeployments");
Assert.requireNotBlank(ruleCode, ErrorCode.BAD_REQUEST, "error.ruleCodeRequired");
```

### 3. Genel Assert (Esnek)

`Assert.notNull()`, `Assert.isTrue()`, vb. → istenen ErrorCode ile fırlatır

```java
Assert.notNull(entity, ErrorCode.NOT_FOUND, "error.entityNotFound");
Assert.isTrue(count > 0, ErrorCode.VALIDATION_ERROR, "error.emptyResult");
Assert.notEmpty(items, ErrorCode.BAD_REQUEST, "error.noItems");
Assert.notBlank(name, ErrorCode.BAD_REQUEST, "error.nameRequired");
```

### 4. Optional Unwrap

```java
// DOGRU — Assert ile
DoraAnalysis analysis = Assert.requirePresent(
    repository.findById(id), ErrorCode.NOT_FOUND, "error.analysisNotFound");

// YANLIS — raw orElseThrow
DoraAnalysis analysis = repository.findById(id)
    .orElseThrow(() -> new RuntimeException("Not found"));  // YASAK
```

## Module-Specific ErrorCode Pattern

Her modülün kendi ErrorCode enum'u olabilir (`ErrorCodeProvider` implement eder):

```java
// Mevcut modül error code'ları:
ErrorCode                → Genel (NOT_FOUND, BAD_REQUEST, CONFLICT, vb.)
DatasourceErrorCode      → DATASOURCE_NOT_FOUND, DATASOURCE_NAME_CONFLICT, ...
GitErrorCode             → COMMIT_NOT_FOUND, REPOSITORY_CLONE_FAILED, ...
IntegrationErrorCode     → TOKEN_REQUIRED, CONNECTION_FAILED, API_REQUEST_FAILED, ...
OrganizationErrorCode    → ORGANIZATION_NOT_FOUND, USER_ALREADY_EXISTS, ...
ExportErrorCode          → EXPORT_NOT_FOUND, EXPORT_FAILED, ...
```

**Yeni modül yazarken:** Modüle özel hata senaryoları varsa `ErrorCodeProvider` implement eden bir enum oluştur.

## YASAK Listesi

| Yasak | Neden | Doğru Alternatif |
|-------|-------|------------------|
| `throw new RuntimeException(msg)` | Framework dışı, ControllerAdvice yakalamaz | `throw new BusinessException(ErrorCode, msg)` |
| `throw new IllegalArgumentException(msg)` | Framework dışı | `Assert.validateNotNull()` veya `Assert.isTrue()` |
| `throw new IllegalStateException(msg)` | Framework dışı | `Assert.requireState()` |
| `throw new NullPointerException(msg)` | Framework dışı | `Assert.notNull()` |
| `throw new UnsupportedOperationException()` | Framework dışı | `throw new BusinessException(ErrorCode.NOT_IMPLEMENTED, msg)` |
| `throw new Exception(msg)` | Checked exception, anlamsız | BeMacroException hiyerarşisi |
| `.orElseThrow(() -> new RuntimeException())` | Raw exception | `Assert.requirePresent(optional, ErrorCode, msg)` |
| Controller içinde try-catch | Manuel error handling | Exception fırlat, ControllerAdvice halletsin |

**TEK İSTİSNA:** Domain value object constructor'larında (`CommitSha`, `Contributor`, `Url` gibi) `IllegalArgumentException` kabul edilir — çünkü domain katmanı framework'e bağımlı olmamalı. Ancak mümkünse `Assert` kullanımı tercih edilir.

## Error Response Akışı

```
Service → Assert/throw BeMacroException
    ↓
BaseControllerAdvice yakalar
    ↓
ErrorDetails oluşturur (code, status, message, localizedMessage, path)
    ↓
HTTP Response (uygun status code ile)
```

**ControllerAdvice tüm hataları yakalar** — controller'da try-catch YAZMA, exception fırlat ve framework'e bırak.

---

# Module Documentation — SCOPE.md

Her modülün `docs/` klasöründe bir `SCOPE.md` dosyası olmalı. Bu dosya modülün kimliğini, sınırlarını, sorumluluklarını ve kullanım kurallarını tanımlar.

## Klasör Yapısı

```
be-macro-{module}/
├── docs/
│   └── SCOPE.md          ← Modül spesifikasyonu
├── src/
│   └── main/java/...
└── pom.xml
```

`docs/` klasörü `src/` ile aynı seviyede, modül root'unda yer alır.

## SCOPE.md Şablonu

Her modülün SCOPE.md dosyası aşağıdaki bölümleri içermeli:

```markdown
# be-macro-{module} — Business Spec

> Son güncelleme: YYYY-MM-DD

---

## 1. Modül Kimliği

| Alan | Değer |
|------|-------|
| **Ne yapar** | Modülün tek cümlelik amacı |
| **Kimin için** | Bu modülü kullanan diğer modüller / aktörler |
| **Olmazsa ne olur** | Modül olmadan ne eksik kalır |

---

## 2. Sorumluluklar

- Bu modülün YAPTIĞI şeyler (madde madde)
- ...

## 3. Sorumluluk DIŞI

- Bu modülün YAPMADIĞI şeyler (sınırları net çiz)
- ...

---

## 4. Bağımlılıklar

### Bu modül şunlara bağımlı:
| Modül | Neden |
|-------|-------|
| `be-macro-widget` | BaseWidgetProvider, WidgetData tipleri |
| `be-macro-statistics` | StatisticsCalculator |

### Bu modüle bağımlı olan:
| Modül | Neden |
|-------|-------|
| `be-macro-server` | Runtime dependency |

---

## 5. Temel Sözleşmeler (Contracts)

Modülün dışarıya sunduğu public API'ler, port interface'leri,
widget type'ları, request/response yapıları burada tanımlanır.

---

## 6. Karar Haritası

| Senaryo | Bu modül mü? | Neden |
|---------|-------------|-------|
| X işlemi | Evet/Hayır | Açıklama |
```

## Kurallar

1. **Yeni modül oluşturulduğunda** `docs/SCOPE.md` dosyası zorunludur — modül SCOPE.md olmadan tamamlanmış sayılmaz.
2. **Mevcut modüllere özellik eklendiğinde** SCOPE.md güncellenmeli — yeni sorumluluk, bağımlılık veya sözleşme eklendiyse.
3. **Modül sınırları net olmalı** — "Sorumluluk DIŞI" bölümü en az "Sorumluluklar" kadar önemli. Hangi işin bu modülde OLMADIĞINI açıkça belirt.
4. **Karar Haritası** karışıklığı önler — "Bu iş hangi modülde yapılır?" sorusuna net cevap verir.
5. **Bağımlılık tablosu** çift yönlü — hem "neye bağımlıyım" hem "bana kim bağımlı" belirtilmeli.
6. **Dil:** SCOPE.md Türkçe veya İngilizce yazılabilir, ancak modül içinde tutarlı olmalı.

---

# Interface-First — Sözleşme Odaklı Geliştirme

**Hiçbir implementasyon doğrudan interface olmadan çalışamaz. Controller'lar da dahil — her şey interface üzerinden hareket eder.**

## Kural

Her servis, her repository, her port — önce interface, sonra implementasyon.

```
Interface (sözleşme)  →  Implementation (gerçekleştirme)
```

Controller dahil tüm katmanlar **interface tipine** bağımlıdır, **concrete class'a değil.**

## Katman Bazında Uygulama

### Controller → Service (Interface üzerinden)

```java
// DOGRU — Controller interface'e bağımlı
@RestController
@RequiredArgsConstructor
public class DoraAnalysisController {
    private final DoraAnalysisService doraAnalysisService; // Interface
}

// Interface
public interface DoraAnalysisService {
    DoraAnalysisResponse create(CreateDoraAnalysisRequest request);
    DoraAnalysisResponse getById(UUID id);
    void delete(UUID id);
}

// Implementation
@Service
@RequiredArgsConstructor
public class DoraAnalysisServiceImpl implements DoraAnalysisService {
    // ...
}
```

```java
// YANLIS — Controller concrete class'a bağımlı
@RestController
public class DoraAnalysisController {
    private final DoraAnalysisServiceImpl service; // YASAK — concrete class
}
```

### Service → Repository/Port (Interface üzerinden)

```java
// DOGRU — Service port interface'e bağımlı
@Service
@RequiredArgsConstructor
public class DeploymentCollectionServiceImpl implements DeploymentCollectionService {
    private final DeploymentRepository deploymentRepository;   // Interface (port)
    private final CicdIntegrationPort cicdIntegrationPort;     // Interface (port)
}

// YANLIS — Service concrete adapter'a bağımlı
@Service
public class DeploymentCollectionServiceImpl {
    private final DeploymentRepositoryAdapter adapter; // YASAK — concrete class
}
```

### Infrastructure Adapter → JPA Repository

```java
// DOGRU — Adapter port interface'i implement eder
@Component
@RequiredArgsConstructor
public class DeploymentRepositoryAdapter implements DeploymentRepository {
    private final DeploymentJpaRepository jpaRepository; // Spring Data (bu seviyede concrete OK)
}
```

## Dependency Injection Akışı

```
Controller
    ↓ injects (interface)
ServiceInterface
    ↑ implements
ServiceImpl
    ↓ injects (interface)
RepositoryPort / OutputPort
    ↑ implements
RepositoryAdapter
    ↓ uses
JpaRepository (Spring Data)
```

Spring `@Service`, `@Component` annotation'ları sayesinde interface tipine inject otomatik çalışır. Birden fazla implementasyon varsa `@Primary` veya `@Qualifier` kullan.

## YASAK Listesi

| Yasak | Neden | Doğru |
|-------|-------|-------|
| Controller'da concrete service class inject etme | Tight coupling | Interface tipini inject et |
| Service'te concrete adapter/repo inject etme | Katman ihlali | Port interface'ini inject et |
| Interface olmadan service yazmak | Test edilemez, değiştirilemez | Önce interface, sonra impl |
| `new ServiceImpl()` ile obje oluşturma | DI bypass | Spring DI kullan, interface üzerinden |

## Naming Convention

| Tip | Interface | Implementation |
|-----|-----------|----------------|
| Service | `DoraAnalysisService` | `DoraAnalysisServiceImpl` |
| Repository Port | `DeploymentRepository` | `DeploymentRepositoryAdapter` |
| Integration Port | `CicdIntegrationPort` | `CicdIntegrationPortAdapter` |
| Widget Data Port | `BottleneckWidgetDataPort` | `GitBottleneckWidgetDataAdapter` |

- Service impl'ları `*Impl` suffix alır
- Repository adapter'ları `*Adapter` suffix alır
- Port adapter'ları `*Adapter` suffix alır

---

# Minimal Code — En İyi Kod Yazmadığın Koddur

**Yazılmayan her satır: test edilmesi gerekmeyen, debug edilmesi gerekmeyen, bakımı yapılması gerekmeyen bir satırdır.**

## Temel Felsefe

Bir özelliği implement etmenin en iyi yolu, mümkün olan en az kodla yapmaktır. Fazla kod = fazla hata, fazla bakım, fazla karmaşıklık. Her satır bir maliyet.

## Kurallar

### 1. Yazmadan Önce Sor: "Bu gerçekten gerekli mi?"

```
[ ] Bu class/method olmadan iş görülür mü?
[ ] Mevcut bir class/method bunu zaten yapıyor mu?
[ ] Bu abstraction gerçekten birden fazla yerde kullanılacak mı?
[ ] Bu validation gerçekten tetiklenebilir mi, yoksa defensive mi yazıyorum?
```

### 2. Premature Abstraction Yapma

```java
// YANLIS — Tek yerde kullanılan helper class
public class DeploymentFrequencyFormatter {
    public static String format(double frequency) {
        return String.format("%.2f/day", frequency);
    }
}
// ... ve sadece bir yerde çağrılıyor

// DOGRU — Inline yap, 3 satırı 1 satıra indir
String formatted = String.format("%.2f/day", frequency);
```

**Kural:** Bir utility/helper en az 3 farklı yerde kullanılmıyorsa, oluşturma. Inline bırak. İhtiyaç gerçekten doğduğunda extract et.

### 3. Defensive Coding Sınırları

```java
// YANLIS — İç servisler arası çağrıda gereksiz null check
public void processDeployment(Deployment deployment) {
    if (deployment == null) return;                    // Kim null gönderecek?
    if (deployment.getId() == null) return;             // Entity'nin ID'si var
    if (deployment.getEnvironment() == null) return;    // Zaten validate edildi
    // asıl iş...
}

// DOGRU — Sadece sınırda validate et (controller girişi, dış API)
public void processDeployment(Deployment deployment) {
    // deployment zaten service katmanında validate edildi, güvenle kullan
    // asıl iş...
}
```

**Kural:** Validation sadece sistem sınırlarında yapılır — controller girişi, dış API yanıtı, kullanıcı input'u. İç method'lar arası defensive null check gereksiz.

### 4. Wrapper / Delegation Sınıfı Yazma

```java
// YANLIS — Sadece delege eden anlamsız wrapper
public class DeploymentQueryService {
    private final DeploymentRepository repo;

    public List<Deployment> findByAnalysisId(UUID id) {
        return repo.findByAnalysisId(id);  // Tek satır delegation
    }

    public Optional<Deployment> findById(UUID id) {
        return repo.findById(id);          // Tek satır delegation
    }
}

// DOGRU — Eğer sadece repository çağrısı ise, doğrudan repository kullan
// Wrapper ancak iş mantığı ekliyorsan anlamlı
```

### 5. Over-engineering İşaretleri

Şunları yapıyorsan dur ve düşün:

| İşaret | Sorun | Çözüm |
|--------|-------|-------|
| Tek implementasyonlu Strategy pattern | Gereksiz abstraction | Direkt yaz, pattern lazım olunca extract et |
| Hiç kullanılmayan method'lar ekleme | "İleride lazım olur" | YAGNI — lazım olduğunda ekle |
| Her field için ayrı validator class | Aşırı granüler | `Assert` mekanizması yeterli |
| 3 satırlık iş için 50 satır boilerplate | Oran bozuk | Basit tut |
| Generic `<T>` her yerde | Gereksiz genelleştirme | Concrete tip yeterli mi? |
| Builder pattern tek field'lı class'ta | Overkill | Constructor veya `@Value` yeterli |
| Event/listener tek bir akış için | Indirection | Direkt method çağrısı yap |

### 6. Satır Sayısı Bilinci

```
Yeni bir class oluşturmadan önce:
→ Bu iş mevcut bir class'a method olarak eklenebilir mi?

Yeni bir method yazmadan önce:
→ Bu iş mevcut bir method'un parametresiyle çözülebilir mi?

Yeni bir modül oluşturmadan önce:
→ Bu iş mevcut bir modülün sorumluluğuna girer mi?
```

### 7. Dead Code Tolerance: SIFIR

```java
// YANLIS — Yorum satırına alınmış eski kod
// public void oldMethod() {
//     // eski implementasyon
// }

// YANLIS — "Belki lazım olur" diye bırakılan unused method
public void unusedHelper() { ... }  // Hiçbir yerden çağrılmıyor

// DOGRU — Silindi. Git history'de duruyor, lazım olursa oradan alınır.
```

**Kural:** Kullanılmayan kod = silinecek kod. Git history var, korkma.

## Özet

```
Çok kod yazmak     → Kolay ama maliyetli
Az kod yazmak      → Zor ama sürdürülebilir
Hiç kod yazmamak   → En iyisi (eğer iş görülüyorsa)
```

**Her PR'da kendine sor: "Bu değişiklikten satır çıkarabilir miyim, eklemeden aynı işi görebilir miyim?"**

---

# Test Standards

**Testler kodu doğrulamak için değil, business'ı doğrulamak için yazılır.**
Bir test "bu method çalışıyor mu?" değil, "bu iş kuralı doğru mu?" sorusuna cevap vermeli.

## Felsefe

```
YANLIS: "CommitService.save() çağrıldığında repository.save() çağrılmalı"
        → Bu kodu test ediyor, business'ı değil.

DOGRU:  "Merge commit'ler work type hesaplamasına dahil edilmemeli"
        → Bu iş kuralını test ediyor.
```

## Test Framework

| Framework | Kullanım |
|-----------|----------|
| JUnit 5 (Jupiter) | Test engine, `@Test`, `@Nested`, `@DisplayName` |
| Mockito | Mock'lama, `@Mock`, `@ExtendWith(MockitoExtension.class)` |
| AssertJ | Assertion, `assertThat()` fluent API (tercih edilen) |
| MockMvc | Controller testleri, `standaloneSetup()` |

## Test Türleri

### Unit Test — İş Kurallarını Doğrula

```java
@ExtendWith(MockitoExtension.class)
class DeploymentFrequencyCalculatorTest {

    @Mock
    private DeploymentRepository deploymentRepository;

    private DeploymentFrequencyCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new DeploymentFrequencyCalculator(deploymentRepository);
    }

    @Nested
    @DisplayName("Deployment frequency classification")
    class FrequencyClassification {

        @Test
        @DisplayName("Daily deployments should classify as ELITE")
        void dailyDeployments_shouldClassifyAsElite() {
            // Given
            var deployments = createDeploymentsWithFrequency(1.0); // 1/day
            when(deploymentRepository.findByAnalysisId(any())).thenReturn(deployments);

            // When
            var result = calculator.calculate(analysisId, dateRange);

            // Then
            assertThat(result.getLevel()).isEqualTo(DoraMetricLevel.ELITE);
            assertThat(result.getFrequencyPerDay()).isGreaterThanOrEqualTo(1.0);
        }

        @Test
        @DisplayName("No deployments should return ZERO frequency")
        void noDeployments_shouldReturnZero() {
            // Given
            when(deploymentRepository.findByAnalysisId(any())).thenReturn(List.of());

            // When
            var result = calculator.calculate(analysisId, dateRange);

            // Then
            assertThat(result.getFrequencyPerDay()).isZero();
            assertThat(result.getLevel()).isEqualTo(DoraMetricLevel.LOW);
        }
    }
}
```

### Controller Test — API Sözleşmesini Doğrula

```java
@ExtendWith(MockitoExtension.class)
class DoraAnalysisControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private DoraAnalysisService doraAnalysisService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
            .standaloneSetup(new DoraAnalysisController(doraAnalysisService))
            .build();
    }

    @Test
    @DisplayName("Create analysis should return 201 with response body")
    void createAnalysis_shouldReturn201() throws Exception {
        // Given
        var request = new CreateDoraAnalysisRequest(...);
        when(doraAnalysisService.create(any())).thenReturn(expectedResponse);

        // When & Then
        mockMvc.perform(post("/api/v1/dora/analyses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.id").exists());
    }
}
```

## Test Yapısı Kuralları

### 1. Naming Convention

```java
// Test class: {TestEdilen}Test.java
CommitMetricsCalculatorTest.java
DoraAnalysisControllerTest.java
DeploymentRepositoryAdapterTest.java

// Test method: {durum}_should{beklenen}
dailyDeployments_shouldClassifyAsElite()
noDeployments_shouldReturnZero()
invalidRequest_shouldReturn400()

// @DisplayName ile business açıklaması (Türkçe veya İngilizce)
@DisplayName("Daily deployments should classify as ELITE")
@DisplayName("Merge commit'ler metrik hesaplamasına dahil edilmemeli")
```

### 2. Given / When / Then Pattern

Her test **3 bölümden** oluşur:

```java
@Test
void testName() {
    // Given — test verisini hazırla
    var deployments = List.of(createDeployment(SUCCESS), createDeployment(FAILED));
    when(repository.findByAnalysisId(any())).thenReturn(deployments);

    // When — test edilen aksiyonu çalıştır
    var result = calculator.calculate(analysisId, dateRange);

    // Then — sonucu doğrula
    assertThat(result.getFailureRate()).isEqualTo(50.0);
}
```

**Her zaman `// Given`, `// When`, `// Then` comment'leri yaz** — okunabilirlik için.

### 3. @Nested ile Grupla

İlgili test'leri `@Nested` class'larla grupla:

```java
class HealthScoreCalculatorTest {

    @Nested
    @DisplayName("Score calculation")
    class ScoreCalculation { ... }

    @Nested
    @DisplayName("Edge cases")
    class EdgeCases { ... }

    @Nested
    @DisplayName("Trend direction")
    class TrendDirection { ... }
}
```

### 4. @DisplayName Zorunlu

Her `@Nested` class ve her `@Test` method'da `@DisplayName` kullan. Test raporlarında business bağlamı görünsün.

### 5. Assertion: AssertJ Tercih Et

```java
// TERCIH — AssertJ (fluent, okunabilir)
assertThat(result).isNotNull();
assertThat(result.getScore()).isEqualTo(85.0);
assertThat(items).hasSize(3);
assertThat(items).extracting("status").contains("ACTIVE", "MERGED");
assertThat(result.getLevel()).isEqualTo(DoraMetricLevel.ELITE);

// KABUL — JUnit 5 (basit durumlar için)
assertEquals(expected, actual);
assertNotNull(value);
assertThrows(ResourceNotFoundException.class, () -> service.getById(unknownId));
```

### 6. Mock Setup: Standalone (Spring Context Yok)

```java
// DOGRU — Mockito standalone, hızlı
@ExtendWith(MockitoExtension.class)
class MyServiceTest {
    @Mock private MyRepository repository;
    private MyService service;

    @BeforeEach
    void setUp() {
        service = new MyService(repository);
    }
}

// YANLIS — Spring context yükleme (yavaş, gereksiz)
@SpringBootTest
class MyServiceTest { ... }
```

**`@SpringBootTest` sadece gerçek integration test'lerde kullanılır** — unit test'lerde YASAK.

## Ne Test Edilmeli, Ne Edilmemeli

### TEST ET:

| Ne | Neden | Örnek |
|----|-------|-------|
| İş kuralları | Sistemin doğru davranışını garanti eder | "Elite seviye >= 1 deploy/gün" |
| Hesaplama/formüller | Matematiksel doğruluk | Mean, median, health score, cycle time |
| Edge case'ler | Sınır durumlar hata üretebilir | Boş liste, null date range, sıfır deploy |
| Hata senaryoları | Hata mesajı ve tipi doğru mu | Not found, validation error, conflict |
| API sözleşmesi | Endpoint doğru status/format dönüyor mu | 201 Created, 404 Not Found, JSON yapısı |
| Veri dönüşümleri | Mapping kayıp/hata var mı | Domain → JPA, Request → Command |

### TEST ETME:

| Ne | Neden |
|----|-------|
| Getter/setter | Lombok üretiyor, test etmenin değeri yok |
| Spring DI wiring | Framework sorumluluğu |
| Repository CRUD (save/findById) | Spring Data JPA sorumluluğu |
| Private method'lar | Public API üzerinden dolaylı test et |
| Sadece delegation yapan method'lar | İç yapıyı test etme, davranışı test et |
| Loglama | Side effect, business değil |

## Test Dosya Yapısı

```
be-macro-{module}/
├── src/
│   ├── main/java/com/bemacro/{module}/
│   │   ├── application/service/MyService.java
│   │   └── presentation/controller/MyController.java
│   └── test/java/com/bemacro/{module}/
│       ├── application/service/MyServiceTest.java      ← Aynı paket yapısı
│       └── presentation/controller/MyControllerTest.java
└── pom.xml
```

Test dosyaları, test edilen class'ın **aynı paket yapısını** takip eder.

---

# Shared Model Modules — `-model` Pattern

Birden fazla modülün kullanacağı DTO'lar, enum'lar ve command'lar **`-model` suffix'li ayrı bir modüle** çıkarılır. Bu circular dependency'yi önler ve cross-module sözleşmeleri netleştirir.

## Ne Zaman `-model` Modülü Oluşturulur?

```
Bir DTO/enum 2+ modül tarafından kullanılacak → -model modülüne koy
Bir DTO/enum sadece 1 modülde kalacak       → ana modülde bırak, -model OLUŞTURMA
```

**Karar ağacı:**

| Durum | Nereye? | Örnek |
|-------|---------|-------|
| DTO sadece kendi modülünde | Ana modül (`application/dto/` veya `presentation/request/`) | `BottleneckDetailWidgetData` → `be-macro-bottleneck-core` |
| DTO 2+ modülde kullanılacak | `-model` modülü | `DeploymentDto` → `be-macro-dora-model` |
| Enum sadece kendi modülünde | Ana modül (`domain/valueobject/`) | `GitWidgetType` → `be-macro-git` |
| Enum 2+ modülde kullanılacak | `-model` modülü | `CicdPlatform` → `be-macro-dora-model` |
| Request/Response DTO dışarıdan kullanılacak | `-model` modülü | `SpecificationAnalysisRequest` → `be-macro-specification-model` |

## Mevcut `-model` Modülleri

| Model Modülü | İçerik | Kullanan Modüller |
|-------------|--------|-------------------|
| `be-macro-datasource-model` | SCMType, IntegrationCategory, DatasourceResponse, Request DTO'lar | datasource, dora, specification, git |
| `be-macro-dora-model` | CicdPlatform, DeploymentStatus, DoraMetricLevel, DeploymentDto | dora |
| `be-macro-specification-model` | AnalysisPlatform, PhaseType, SpecificationAnalysisRequest/Response | specification |
| `be-macro-settings-model` | GlobalDevelopmentSettingsDto, RuleOverrideConfig | settings, git |
| `be-macro-integration-github-model` | GitHubUser | integration-github |

## `-model` Modülü Yapısı

```
be-macro-{module}-model/
├── src/main/java/com/bemacro/{module}/model/
│   ├── dto/                    ← Shared DTO'lar
│   │   ├── request/            ← Request DTO'lar (opsiyonel)
│   │   └── response/           ← Response DTO'lar (opsiyonel)
│   ├── enums/                  ← Shared enum'lar
│   └── command/                ← Shared command'lar (opsiyonel)
└── pom.xml
```

## Kurallar

### 1. `-model` Modülü Hafif Olmalı

```xml
<!-- SADECE bunlar — Spring, JPA, veritabanı bağımlılığı YASAK -->
<dependencies>
    <dependency>lombok</dependency>
    <dependency>jackson-annotations</dependency>
    <dependency>jakarta.validation-api</dependency>
    <dependency>be-macro-common</dependency>  <!-- gerekirse -->
</dependencies>
```

**`-model` modülünde OLMAYACAKLAR:**
- Service class'ları
- Repository / JPA entity'leri
- Spring `@Component`, `@Service`, `@Configuration`
- Business logic
- Spring Boot starter'ları

### 2. Ana Modül Kendi `-model`'ine Bağımlı

```
be-macro-dora → depends on → be-macro-dora-model
be-macro-git  → depends on → be-macro-datasource-model (cross-module)
                              be-macro-settings-model   (cross-module)
```

### 3. `-model` Modülleri Birbirine Bağımlı OLMAMALI

```
be-macro-dora-model → depends on → be-macro-specification-model  ← YASAK
```

`-model` modülleri arasında bağımlılık oluşturma. Sadece `be-macro-common` gibi temel utility modüllerine bağımlı olabilir.

### 4. Sadece Immutable Tipler

`-model` içindeki class'lar mümkün olduğunca immutable olmalı:

```java
// TERCIH — Record veya @Value (immutable)
@Value
@Builder
public class DeploymentDto {
    UUID id;
    String environment;
    DeploymentStatus status;
    Instant completedAt;
}

// KABUL — Lombok @Data (request DTO'lar için)
@Data
@Builder
public class CreateDatasourceRequest {
    @NotBlank String name;
    @NotNull SCMType scmType;
}
```

### 5. Gereksiz `-model` Oluşturma

Eğer bir DTO sadece tek modülde kullanılıyorsa `-model` modülüne ÇIKARMA. Ana modülde bırak. İhtiyaç doğduğunda extract et — önceden değil.
