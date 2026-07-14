# be-macro-widget - Module Scope

## Purpose
Widget framework module that defines **contracts and shared infrastructure** for building widgets.
No business logic or domain-specific DTOs/services belong here.

## What This Module Does
- Defines the `WidgetProvider<T, R>` interface (contract for all widget implementations)
- Provides `BaseWidgetProvider` abstract class (shared utilities: date, filter, pagination, validation)
- Runs `WidgetRegistry` for auto-discovery and dispatch of widget providers
- Defines `WidgetType` interface for namespace + name standardization
- Defines `WidgetMetadata` for frontend capability discovery (type, title, description, filters, pagination, sorting, visualizationType)
- Provides generic response types: `ScorecardWidgetData`, `ChartWidgetData`, `TableWidgetData`, `CardListWidgetData`, `ComparisonValue`
- Defines generic request types: `WidgetRequest` (abstract base), `DateRange`, `PageCriteria`, `SortCriteria`, `SearchCriteria`, `SearchAttribute`
- Defines shared enums: `SortDirection`, `CalculationMethod`, `HealthStatus`, `VisualizationType`, `WidgetSize`, `FilterType`
- Defines `ColumnKey` interface and `WidgetNotFoundException`

## What This Module Does NOT Do
- Does NOT contain domain-specific widget data types (e.g., `CodeVolumeWidgetData` belongs in `be-macro-git`)
- Does NOT contain statistical calculations (`StatisticsCalculator` lives in `be-macro-statistics`)
- Does NOT contain styling/color configurations (no `WidgetStyleConfig`, no `WidgetStyleFactory`)
- Does NOT contain color codes in enums (e.g., `HealthStatus` has only enum values + scoring logic)
- Does NOT contain any business logic or domain-specific services

## Dependencies
- `be-macro-common` - shared utilities
- `be-macro-statistics` - `StatisticsCalculator` (injected in `BaseWidgetProvider`)

## Package Structure (Hexagonal Architecture)

```
com.bemacro.widget/
├── application/
│   ├── dto/
│   │   ├── request/        WidgetRequest, DateRange, PageCriteria, SortCriteria, SearchCriteria, SearchAttribute
│   │   └── response/       WidgetData, ScorecardWidgetData, ChartWidgetData, TableWidgetData, CardListWidgetData, ComparisonValue
│   └── service/            WidgetProvider, BaseWidgetProvider, WidgetRegistry
└── domain/
    ├── WidgetType           (interface)
    ├── ColumnKey            (interface)
    ├── WidgetMetadata       (DTO)
    ├── exception/           WidgetNotFoundException
    └── valueobject/         HealthStatus, VisualizationType, WidgetSize, FilterType, CalculationMethod, SortDirection
```

## Key Classes

| Class | Package | Type | Purpose |
|-------|---------|------|---------|
| `WidgetProvider<T, R>` | application.service | Interface | Contract for all widget implementations |
| `BaseWidgetProvider<T, R>` | application.service | Abstract Class | Shared utilities (date, filter, pagination) |
| `WidgetRegistry` | application.service | Component | Auto-discovery + dispatch |
| `WidgetType` | domain | Interface | Namespace + name standard |
| `WidgetMetadata` | domain | DTO | Widget capability metadata for frontend |
| `WidgetData` | application.dto.response | Interface | Marker for all widget responses (polymorphic) |
| `WidgetRequest` | application.dto.request | Abstract Class | Base for all widget requests |
| `HealthStatus` | domain.valueobject | Enum | Health indicators with scoring logic |
| `VisualizationType` | domain.valueobject | Enum | Widget visualization type hint for frontend |

## Rules
1. New domain-specific `WidgetData` subtypes must be created in their respective domain modules
2. Domain modules register their `WidgetData` subtypes via Jackson `ObjectMapper` configuration
3. All widget providers implement `WidgetProvider<T, R>` and are auto-discovered by Spring
4. No color codes, hex values, or styling information should exist in this module
5. Package structure follows hexagonal architecture: `application/` (DTOs + services) and `domain/` (interfaces + valueobjects + exceptions)
