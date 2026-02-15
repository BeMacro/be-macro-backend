# Team Metric Provider - Technical Documentation

## Overview

**TeamMetricProvider** is a system that enables teams to configure their metric data sources (DevelopmentAnalysis and SpecificationAnalysis). A team can combine multiple Git repository analyses and Jira/Azure DevOps board analyses under a single "provider".

## Problem Statement

In the previous architecture:
- `DevelopmentAnalysis` (Git repo analysis) and `SpecificationAnalysis` (Jira/Azure board analysis) were only linked to datasources
- There was no direct relationship between teams and analyses
- A mechanism to define "which repos and boards a team should collect metrics from" was missing

## Solution

**TeamMetricProvider** and **TeamMetricSource** entities provide centralized management of team metric sources.

```
┌─────────────────────────────────────────────────────────────────┐
│                          ORGANIZATION                            │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │                        TEAM A                             │  │
│  │  ┌─────────────────────────────────────────────────────┐  │  │
│  │  │           TeamMetricProvider                        │  │  │
│  │  │  name: "Backend Team Metrics"                       │  │  │
│  │  │  enabled: true                                      │  │  │
│  │  │  ┌─────────────────────────────────────────────┐    │  │  │
│  │  │  │ Sources:                                    │    │  │  │
│  │  │  │  • Source 1: DevAnalysis X (backend-mono)  │    │  │  │
│  │  │  │  • Source 2: DevAnalysis Y (shared-libs)   │    │  │  │
│  │  │  │  • Source 3: SpecAnalysis Z (PROJ Jira)    │    │  │  │
│  │  │  └─────────────────────────────────────────────┘    │  │  │
│  │  └─────────────────────────────────────────────────────┘  │  │
│  └───────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
```

---

## Architecture

The module is designed following **Clean Architecture** principles:

```
com.bemacro.organization
├── domain/
│   ├── entity/
│   │   ├── TeamMetricProvider.java      # Main provider entity
│   │   └── TeamMetricSource.java        # Analysis connection entity
│   ├── enums/
│   │   └── AnalysisType.java            # DEVELOPMENT | SPECIFICATION
│   └── exception/
│       ├── TeamMetricProviderNotFoundException.java
│       ├── TeamMetricSourceNotFoundException.java
│       └── DuplicateMetricSourceException.java
├── application/
│   ├── service/
│   │   └── TeamMetricProviderService.java
│   └── port/output/
│       └── TeamMetricProviderRepository.java
├── infrastructure/
│   └── adapter/persistence/
│       ├── TeamMetricProviderJpaRepository.java
│       ├── TeamMetricSourceJpaRepository.java
│       └── TeamMetricProviderPersistenceAdapter.java
└── presentation/
    ├── controller/
    │   └── TeamMetricProviderController.java
    ├── dto/
    │   ├── CreateTeamMetricProviderRequest.java
    │   ├── UpdateTeamMetricProviderRequest.java
    │   ├── AddMetricSourceRequest.java
    │   ├── TeamMetricProviderResponse.java
    │   └── TeamMetricSourceResponse.java
    └── mapper/
        └── TeamMetricProviderMapper.java
```

---

## Domain Models

### TeamMetricProvider

Represents a team's metric collection configuration.

| Field | Type | Description |
|-------|------|-------------|
| `id` | UUID | Unique identifier (from BaseEntity) |
| `team` | Team | Associated team |
| `name` | String | Provider name (e.g., "Backend Team Metrics") |
| `enabled` | Boolean | Is active? |
| `sources` | List<TeamMetricSource> | Connected analysis sources |
| `createdAt` | Instant | Creation timestamp |
| `lastModifiedAt` | Instant | Last update timestamp |

```java
@Entity
@Table(name = "team_metric_providers")
public class TeamMetricProvider extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    @OneToMany(mappedBy = "provider", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TeamMetricSource> sources = new ArrayList<>();
}
```

### TeamMetricSource

Represents the connection between a Provider and an Analysis.

| Field | Type | Description |
|-------|------|-------------|
| `id` | UUID | Unique identifier |
| `provider` | TeamMetricProvider | Associated provider |
| `analysisId` | UUID | DevelopmentAnalysis or SpecificationAnalysis ID |
| `analysisType` | AnalysisType | DEVELOPMENT or SPECIFICATION |
| `enabled` | Boolean | Is this source active? |

```java
@Entity
@Table(name = "team_metric_sources",
       uniqueConstraints = @UniqueConstraint(
           columnNames = {"provider_id", "analysis_id"}))
public class TeamMetricSource extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "provider_id", nullable = false)
    private TeamMetricProvider provider;

    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

    @Enumerated(EnumType.STRING)
    @Column(name = "analysis_type", nullable = false)
    private AnalysisType analysisType;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;
}
```

### AnalysisType Enum

```java
public enum AnalysisType {
    DEVELOPMENT,    // Git/SCM analyses (DevelopmentAnalysis)
    SPECIFICATION   // Jira/Azure DevOps analyses (SpecificationAnalysis)
}
```

---

## Database Schema

```sql
-- Team Metric Provider table
CREATE TABLE team_metric_providers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    team_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    last_modified_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version BIGINT
);

-- Team Metric Source table (links providers to analyses)
CREATE TABLE team_metric_sources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_id UUID NOT NULL REFERENCES team_metric_providers(id) ON DELETE CASCADE,
    analysis_id UUID NOT NULL,
    analysis_type VARCHAR(50) NOT NULL CHECK (analysis_type IN ('DEVELOPMENT', 'SPECIFICATION')),
    enabled BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    last_modified_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version BIGINT,
    CONSTRAINT uk_provider_analysis UNIQUE (provider_id, analysis_id)
);

-- Indexes for common queries
CREATE INDEX idx_tmp_team ON team_metric_providers(team_id);
CREATE INDEX idx_tmp_enabled ON team_metric_providers(enabled);
CREATE INDEX idx_tms_provider ON team_metric_sources(provider_id);
CREATE INDEX idx_tms_analysis ON team_metric_sources(analysis_id, analysis_type);
CREATE INDEX idx_tms_enabled ON team_metric_sources(enabled);
```

### Entity Relationship Diagram

```
                    ┌─────────────────────┐
                    │        teams        │
                    │─────────────────────│
                    │ id (PK)             │
                    │ org_id (FK)         │
                    │ name                │
                    │ ...                 │
                    └──────────┬──────────┘
                               │ 1:N
                               ▼
               ┌───────────────────────────────┐
               │      team_metric_providers    │
               │───────────────────────────────│
               │ id (PK)                       │
               │ team_id (FK → teams.id)       │
               │ name                          │
               │ enabled                       │
               └───────────────┬───────────────┘
                               │ 1:N
                               ▼
               ┌───────────────────────────────┐
               │       team_metric_sources     │
               │───────────────────────────────│
               │ id (PK)                       │
               │ provider_id (FK)              │
               │ analysis_id (UUID)            │──▶ development_analyses.id
               │ analysis_type (ENUM)          │    or specification_analysis.id
               │ enabled                       │
               └───────────────────────────────┘
```

---

## REST API Endpoints

### Base URL

```
/api/v1/teams/{teamId}/metric-providers
```

### Endpoint List

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/v1/teams/{teamId}/metric-providers` | Create provider |
| `GET` | `/api/v1/teams/{teamId}/metric-providers` | List all providers for team |
| `GET` | `/api/v1/teams/{teamId}/metric-providers/{id}` | Get provider details |
| `PUT` | `/api/v1/teams/{teamId}/metric-providers/{id}` | Update provider |
| `DELETE` | `/api/v1/teams/{teamId}/metric-providers/{id}` | Delete provider |
| `POST` | `/api/v1/teams/{teamId}/metric-providers/{id}/sources` | Add source to provider |
| `GET` | `/api/v1/teams/{teamId}/metric-providers/{id}/sources` | List provider's sources |
| `DELETE` | `/api/v1/teams/{teamId}/metric-providers/{id}/sources/{sourceId}` | Remove source |

---

## API Usage Examples

### 1. Create Provider (with Sources)

```bash
POST /api/v1/teams/{teamId}/metric-providers
Content-Type: application/json

{
  "name": "Backend Team Metrics",
  "enabled": true,
  "sources": [
    {
      "analysisId": "dev-analysis-uuid-1",
      "analysisType": "DEVELOPMENT",
      "enabled": true
    },
    {
      "analysisId": "spec-analysis-uuid-2",
      "analysisType": "SPECIFICATION",
      "enabled": true
    }
  ]
}
```

**Response (201 Created):**
```json
{
  "id": "provider-uuid",
  "teamId": "team-uuid",
  "name": "Backend Team Metrics",
  "enabled": true,
  "sources": [
    {
      "id": "source-uuid-1",
      "analysisId": "dev-analysis-uuid-1",
      "analysisType": "DEVELOPMENT",
      "enabled": true
    },
    {
      "id": "source-uuid-2",
      "analysisId": "spec-analysis-uuid-2",
      "analysisType": "SPECIFICATION",
      "enabled": true
    }
  ]
}
```

### 2. Create Provider (without Sources)

```bash
POST /api/v1/teams/{teamId}/metric-providers
Content-Type: application/json

{
  "name": "Empty Provider"
}
```

### 3. List Team's Providers

```bash
GET /api/v1/teams/{teamId}/metric-providers
```

**Response (200 OK):**
```json
[
  {
    "id": "provider-uuid-1",
    "teamId": "team-uuid",
    "name": "Backend Team Metrics",
    "enabled": true,
    "sources": [...]
  },
  {
    "id": "provider-uuid-2",
    "teamId": "team-uuid",
    "name": "Frontend Team Metrics",
    "enabled": false,
    "sources": [...]
  }
]
```

### 4. Update Provider

```bash
PUT /api/v1/teams/{teamId}/metric-providers/{providerId}
Content-Type: application/json

{
  "name": "Updated Provider Name",
  "enabled": false
}
```

### 5. Add Source to Provider

```bash
POST /api/v1/teams/{teamId}/metric-providers/{providerId}/sources
Content-Type: application/json

{
  "analysisId": "new-analysis-uuid",
  "analysisType": "DEVELOPMENT",
  "enabled": true
}
```

**Response (201 Created):**
```json
{
  "id": "new-source-uuid",
  "analysisId": "new-analysis-uuid",
  "analysisType": "DEVELOPMENT",
  "enabled": true
}
```

### 6. Remove Source

```bash
DELETE /api/v1/teams/{teamId}/metric-providers/{providerId}/sources/{sourceId}
```

**Response (204 No Content)**

### 7. Delete Provider

```bash
DELETE /api/v1/teams/{teamId}/metric-providers/{providerId}
```

**Response (204 No Content)**

> **Note:** When a provider is deleted, all connected sources are also deleted via cascade.

---

## Exception Handling

| Exception | HTTP Status | Description |
|-----------|-------------|-------------|
| `TeamNotFoundException` | 404 | Team not found |
| `TeamMetricProviderNotFoundException` | 404 | Provider not found |
| `TeamMetricSourceNotFoundException` | 404 | Source not found |
| `DuplicateMetricSourceException` | 409 | Same analysis already exists in this provider |

---

## Business Logic

### 1. Duplicate Source Check

The same `analysisId` cannot be added twice to a provider:

```java
public TeamMetricSource addSource(UUID providerId, AddMetricSourceRequest request) {
    if (providerRepository.existsSource(providerId, request.analysisId())) {
        throw new DuplicateMetricSourceException(providerId, request.analysisId());
    }
    // ...
}
```

### 2. Cascade Delete

When a provider is deleted, all connected sources are automatically deleted:

```java
@OneToMany(mappedBy = "provider", cascade = CascadeType.ALL, orphanRemoval = true)
private List<TeamMetricSource> sources;
```

### 3. Source Ownership Validation

When deleting a source, it's validated that the source belongs to the specified provider:

```java
public void removeSource(UUID providerId, UUID sourceId) {
    TeamMetricSource source = providerRepository.findSourceById(sourceId)
        .orElseThrow(() -> new TeamMetricSourceNotFoundException(sourceId));
    
    if (!source.getProvider().getId().equals(providerId)) {
        throw new TeamMetricSourceNotFoundException(sourceId);
    }
    
    providerRepository.deleteSourceById(providerId, sourceId);
}
```

---

## Repository Layer

### TeamMetricProviderRepository (Port)

```java
public interface TeamMetricProviderRepository {
    
    // Provider operations
    TeamMetricProvider save(TeamMetricProvider provider);
    Optional<TeamMetricProvider> findById(UUID id);
    List<TeamMetricProvider> findByTeamId(UUID teamId);
    List<TeamMetricProvider> findByTeamIdAndEnabledTrue(UUID teamId);
    void deleteById(UUID id);
    
    // Source operations
    TeamMetricSource saveSource(TeamMetricSource source);
    List<TeamMetricSource> findSourcesByProviderId(UUID providerId);
    Optional<TeamMetricSource> findSourceById(UUID sourceId);
    void deleteSourceById(UUID providerId, UUID sourceId);
    boolean existsSource(UUID providerId, UUID analysisId);
}
```

### JPA Repository Methods

```java
// TeamMetricProviderJpaRepository
List<TeamMetricProvider> findByTeamId(UUID teamId);
List<TeamMetricProvider> findByTeamIdAndEnabledTrue(UUID teamId);

// TeamMetricSourceJpaRepository
List<TeamMetricSource> findByProviderId(UUID providerId);
Optional<TeamMetricSource> findByProviderIdAndAnalysisId(UUID providerId, UUID analysisId);
void deleteByProviderIdAndId(UUID providerId, UUID id);
boolean existsByProviderIdAndAnalysisId(UUID providerId, UUID analysisId);
List<TeamMetricSource> findByAnalysisIdAndAnalysisType(UUID analysisId, AnalysisType analysisType);
```

---

## DTO Structure

### Request DTOs

```java
// CreateTeamMetricProviderRequest
public record CreateTeamMetricProviderRequest(
    String name,
    Boolean enabled,
    List<SourceRequest> sources
) {
    public record SourceRequest(
        UUID analysisId,
        AnalysisType analysisType,
        Boolean enabled
    ) {}
}

// UpdateTeamMetricProviderRequest
public record UpdateTeamMetricProviderRequest(
    String name,
    Boolean enabled
) {}

// AddMetricSourceRequest
public record AddMetricSourceRequest(
    UUID analysisId,
    AnalysisType analysisType,
    Boolean enabled
) {}
```

### Response DTOs

```java
// TeamMetricProviderResponse
public record TeamMetricProviderResponse(
    UUID id,
    UUID teamId,
    String name,
    Boolean enabled,
    List<TeamMetricSourceResponse> sources
) {}

// TeamMetricSourceResponse
public record TeamMetricSourceResponse(
    UUID id,
    UUID analysisId,
    AnalysisType analysisType,
    Boolean enabled
) {}
```

---

## Widget Integration (Future)

TeamMetricProvider is designed to integrate with the widget system:

```
Widget Request (providerId)
        │
        ▼
TeamMetricProviderService
        │
        ▼
┌───────────────────────────┐
│  TeamMetricSource List    │
│  ┌─────────────────────┐  │
│  │ DEVELOPMENT: id-1   │──┼──▶ DevelopmentAnalysis → Git Metrics
│  │ DEVELOPMENT: id-2   │──┼──▶ DevelopmentAnalysis → Git Metrics
│  │ SPECIFICATION: id-3 │──┼──▶ SpecificationAnalysis → Jira Metrics
│  └─────────────────────┘  │
└───────────────────────────┘
        │
        ▼
  Aggregate Metrics
        │
        ▼
  Widget Response
```

### Example Widget Integration

```java
@Component
public class TeamMetricWidgetProvider extends BaseWidgetProvider<TeamMetricWidgetData, TeamMetricWidgetRequest> {

    @Autowired
    private TeamMetricProviderService providerService;

    @Override
    public TeamMetricWidgetData getData(TeamMetricWidgetRequest request) {
        TeamMetricProvider provider = providerService.findById(request.getProviderId());
        
        List<TeamMetricSource> sources = provider.getSources().stream()
            .filter(TeamMetricSource::getEnabled)
            .toList();
        
        // Collect and aggregate metrics from each source
        Map<AnalysisType, List<MetricData>> aggregatedMetrics = aggregateMetrics(sources);
        
        return buildWidgetData(aggregatedMetrics);
    }
}
```

---

## Best Practices

1. **Provider Naming**: Use meaningful names that describe the team (e.g., "Backend Team Metrics")

2. **Using Enabled Flag**: Use `enabled=false` to temporarily disable instead of deleting

3. **Source Limitation**: Avoid having too many sources in a single provider (for performance)

4. **AnalysisType Accuracy**: `analysisId` and `analysisType` must be compatible:
   - `DEVELOPMENT` → An ID from `DevelopmentAnalysis` table
   - `SPECIFICATION` → An ID from `SpecificationAnalysis` table

5. **Cascade Delete Awareness**: When a provider is deleted, all sources are deleted - consider this behavior

---

## Migration

### Flyway Migration: V23__23_team_metric_providers.sql

```sql
-- V23: Team Metric Providers - Configuration for teams to define metric data sources

-- Team Metric Provider table
CREATE TABLE team_metric_providers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    team_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    last_modified_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version BIGINT
);

-- Team Metric Source table (links providers to analyses)
CREATE TABLE team_metric_sources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_id UUID NOT NULL REFERENCES team_metric_providers(id) ON DELETE CASCADE,
    analysis_id UUID NOT NULL,
    analysis_type VARCHAR(50) NOT NULL CHECK (analysis_type IN ('DEVELOPMENT', 'SPECIFICATION')),
    enabled BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    last_modified_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version BIGINT,
    CONSTRAINT uk_provider_analysis UNIQUE (provider_id, analysis_id)
);

-- Indexes for common queries
CREATE INDEX idx_tmp_team ON team_metric_providers(team_id);
CREATE INDEX idx_tmp_enabled ON team_metric_providers(enabled);
CREATE INDEX idx_tms_provider ON team_metric_sources(provider_id);
CREATE INDEX idx_tms_analysis ON team_metric_sources(analysis_id, analysis_type);
CREATE INDEX idx_tms_enabled ON team_metric_sources(enabled);

-- Comment on tables
COMMENT ON TABLE team_metric_providers IS 'Configuration for teams to define metric data sources (DevelopmentAnalysis, SpecificationAnalysis)';
COMMENT ON TABLE team_metric_sources IS 'Links TeamMetricProvider to specific analyses (Development or Specification)';
COMMENT ON COLUMN team_metric_sources.analysis_type IS 'Type of analysis: DEVELOPMENT for Git/SCM, SPECIFICATION for Jira/Azure DevOps';
```

---

## Related Documentation

- [Organization Module](./ORGANIZATION_MODULE.md) - Team and organization structure
- [Widget Architecture](../../be-macro-widget/docs/WIDGET_ARCHITECTURE.md) - Widget system
- [Development Analysis](../../be-macro-git/docs/architecture.md) - Git analysis structure
