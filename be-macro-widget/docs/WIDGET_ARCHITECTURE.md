# be-macro-widget Module Architecture

## Overview

The `be-macro-widget` module provides a generic widget infrastructure for building reusable, type-safe widgets across different domains (bottleneck analysis, git metrics, specification tracking, etc.).

## Design Principles

1. **Generic Infrastructure**: Domain-agnostic widget framework that can be extended by any module
2. **Type Safety**: Compile-time type checking through Java generics
3. **Consistent API**: Unified request/response patterns across all widgets
4. **Reusable Components**: Common response types (Chart, Table, Scorecard) shared across domains
5. **Extensibility**: Easy to add new widget types without modifying core infrastructure

## Module Structure

```
be-macro-widget/
├── docs/
│   └── WIDGET_ARCHITECTURE.md
└── src/main/java/com/bemacro/widget/
    ├── service/                    # Core widget services
    │   ├── WidgetProvider.java     # Widget provider interface
    │   ├── BaseWidgetProvider.java # Base implementation
    │   └── WidgetRegistry.java     # Provider discovery
    ├── model/
    │   ├── request/                # Request DTOs
    │   │   ├── WidgetRequest.java  # Base request
    │   │   ├── DateRange.java
    │   │   ├── PageCriteria.java
    │   │   ├── SortCriteria.java
    │   │   └── SearchCriteria.java
    │   └── response/               # Response DTOs
    │       ├── WidgetData.java     # Marker interface
    │       ├── ChartWidgetData.java
    │       ├── TableWidgetData.java
    │       ├── ScorecardWidgetData.java
    │       ├── CardListWidgetData.java
    │       └── ComparisonValue.java
    ├── domain/                     # Domain objects
    │   ├── WidgetType.java         # Widget type interface
    │   ├── WidgetMetadata.java     # Widget metadata
    │   ├── TrendDirection.java     # INCREASED/DECREASED/STABLE
    │   └── ColumnKey.java
    ├── math/                       # Calculation utilities
    │   └── StatisticsCalculator.java
    └── exception/
        └── WidgetNotFoundException.java
```

## Core Components

### 1. WidgetProvider Interface

The main contract for widget implementations:

```java
public interface WidgetProvider<T extends WidgetData, R extends WidgetRequest> {

    // Widget type identifier
    WidgetType getType();

    // Generate widget data from request
    T getData(R request);

    // Widget metadata for discovery
    WidgetMetadata getMetadata();

    // Request class for deserialization
    Class<R> getRequestClass();
}
```

### 2. BaseWidgetProvider

Abstract base class providing common functionality:

```java
public abstract class BaseWidgetProvider<T extends WidgetData, R extends WidgetRequest>
        implements WidgetProvider<T, R> {

    // Common validation logic
    protected void validateRequest(R request) {
        Assert.requireState(request.getAnalysisId() != null, ...);
    }

    // Default widget type from getType()
    @Override
    public String getWidgetType() {
        return getType().getFullType();
    }
}
```

### 3. WidgetRegistry

Service for discovering and retrieving widget providers:

```java
@Service
public class WidgetRegistry {

    private final List<WidgetProvider<?, ?>> providers;

    public WidgetProvider<?, ?> getProvider(String widgetType) {
        return providers.stream()
            .filter(p -> p.getType().getFullType().equals(widgetType))
            .findFirst()
            .orElseThrow(() -> new WidgetNotFoundException(widgetType));
    }

    public List<WidgetMetadata> getAllMetadata() {
        return providers.stream()
            .map(WidgetProvider::getMetadata)
            .toList();
    }
}
```

## Request Model

### WidgetRequest (Base)

```java
@Data
@SuperBuilder
public class WidgetRequest {
    private UUID analysisId;        // Analysis context
    private String contextType;     // "DEVELOPMENT" | "SPECIFICATION"
    private DateRange dateRange;    // Time period
    private Map<String, Object> filters;  // Dynamic filters
}
```

### DateRange

```java
@Data
@Builder
public class DateRange {
    private LocalDate startDate;
    private LocalDate endDate;
}
```

## Response Model

### WidgetData (Marker Interface)

```java
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = ChartWidgetData.class, name = "CHART"),
    @JsonSubTypes.Type(value = TableWidgetData.class, name = "TABLE"),
    @JsonSubTypes.Type(value = ScorecardWidgetData.class, name = "SCORECARD"),
    @JsonSubTypes.Type(value = CardListWidgetData.class, name = "CARD_LIST")
})
public interface WidgetData {
    // Marker interface for polymorphic serialization
}
```

### Common Response Types

| Type | Use Case | Key Fields |
|------|----------|------------|
| `ChartWidgetData` | Line, bar, area charts | `data`, `xField`, `yField`, `seriesField` |
| `TableWidgetData` | Data tables with pagination | `rows`, `columns`, `total` |
| `ScorecardWidgetData` | Single metric display | `value`, `suffix`, `description` |
| `CardListWidgetData` | Card-based lists | `items`, `total` |

### ComparisonValue

For widgets showing trends:

```java
@Data
@Builder
public class ComparisonValue {
    private Number current;
    private Number previous;
    private Double changePercentage;
    private TrendDirection direction;  // INCREASED, DECREASED, STABLE
}
```

## Widget Type System

### WidgetType Interface

```java
public interface WidgetType {
    String getNamespace();  // e.g., "BOTTLENECK", "GIT"
    String getName();       // e.g., "HEALTH_SCORE"
    String getTitle();      // Human-readable title
    String getDescription();

    default String getFullType() {
        return getNamespace() + "." + getName();
    }
}
```

### Example: Implementing WidgetType

```java
public enum BottleneckWidgetType implements WidgetType {

    BOTTLENECK_HEALTH_SCORE("Health Score", "Overall health percentage"),
    BOTTLENECK_SEVERITY_SUMMARY("Severity Summary", "CRITICAL/WARNING/INFO counts"),
    BOTTLENECK_TREND("Trend", "Severity trend over time"),
    BOTTLENECK_LIST("List", "All detected bottlenecks");

    private static final String NAMESPACE = "BOTTLENECK";

    @Override
    public String getNamespace() { return NAMESPACE; }

    @Override
    public String getName() { return this.name(); }
}
```

## Usage Flow

```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│   HTTP Request  │────▶│  WidgetRegistry │────▶│ WidgetProvider  │
│   (widgetType)  │     │   (find provider)│     │   (getData)     │
└─────────────────┘     └─────────────────┘     └─────────────────┘
                                                        │
                                                        ▼
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│  HTTP Response  │◀────│   WidgetData    │◀────│  Domain Logic   │
│     (JSON)      │     │ (Chart/Table/..)│     │  (calculations) │
└─────────────────┘     └─────────────────┘     └─────────────────┘
```

## Extending the Widget System

### Step 1: Create Domain-Specific Request (Optional)

```java
// In your module (e.g., be-macro-bottleneck-core)
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
public class BottleneckWidgetRequest extends WidgetRequest {
    private BottleneckWidgetType bottleneckWidgetType;
}
```

### Step 2: Create Abstract Base Provider (Optional)

```java
public abstract class AbstractBottleneckWidgetProvider<T extends WidgetData>
        extends BaseWidgetProvider<T, BottleneckWidgetRequest> {

    @Autowired
    protected BottleneckMathCalculator calculator;

    @Autowired
    protected List<BottleneckWidgetDataPort> dataPorts;

    protected List<BottleneckResultDto> fetchResults(BottleneckWidgetRequest request) {
        BottleneckWidgetDataPort port = getDataPort(request.getContextType());
        return port.getResults(request.getAnalysisId(), ...);
    }
}
```

### Step 3: Implement Concrete Provider

```java
@Component
public class HealthScoreWidgetProvider
        extends AbstractBottleneckWidgetProvider<ScorecardWidgetData> {

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_HEALTH_SCORE;
    }

    @Override
    public ScorecardWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);

        // Calculate health score
        HealthScoreResult health = calculator.calculateHealthScore(...);

        return ScorecardWidgetData.builder()
            .value(ComparisonValue.builder()
                .current(health.getHealthScore())
                .direction(TrendDirection.STABLE)
                .build())
            .suffix("%")
            .description("Health score based on OK bottleneck types")
            .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
            .type(getType().getFullType())
            .title(getType().getTitle())
            .description(getType().getDescription())
            .visualizationType("SCORECARD")
            .build();
    }
}
```

## Math Utilities

### StatisticsCalculator

Common calculation utilities:

```java
@Component
public class StatisticsCalculator {

    // Calculate percentage change between periods
    public double calculateTrend(double current, double previous) {
        if (previous == 0) return current > 0 ? 100.0 : 0.0;
        return ((current - previous) / previous) * 100.0;
    }

    // Calculate average
    public double calculateAverage(List<Double> values) { ... }

    // Calculate percentile
    public double calculatePercentile(List<Double> values, int percentile) { ... }
}
```

## Best Practices

1. **Use Generic Response Types**: Prefer `ChartWidgetData`, `TableWidgetData` over custom types
2. **Validate Early**: Override `validateRequest()` to catch errors early
3. **Namespace Widget Types**: Use `NAMESPACE.NAME` format (e.g., `BOTTLENECK.HEALTH_SCORE`)
4. **Document Metadata**: Provide clear title and description in `getMetadata()`
5. **Handle Empty Data**: Return meaningful empty states, not null
6. **Use ComparisonValue**: For any widget showing trends or comparisons

## Module Dependencies

```
be-macro-widget (generic infrastructure)
       ↑
       │ extends
       │
be-macro-bottleneck-core (bottleneck widgets)
       ↑
       │ implements data port
       │
be-macro-git / be-macro-specification (domain data)
```

## Related Documentation

- [Bottleneck Widget Implementation](../../be-macro-bottleneck-core/docs/BOTTLENECK_WIDGETS.md)
- [Widget API Reference](./WIDGET_API.md)
