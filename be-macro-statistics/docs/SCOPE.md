# be-macro-statistics - Module Scope

## Purpose
Shared statistical calculation utilities used across multiple modules.
Pure math operations with no domain-specific logic.

## What This Module Does
- Provides `StatisticsCalculator` component with common statistical methods
- Defines `TrendDirection` enum (INCREASED, DECREASED, STABLE)

## What This Module Does NOT Do
- Does NOT contain widget framework code (that's `be-macro-widget`)
- Does NOT contain domain-specific calculations
- Does NOT contain visualization or presentation logic

## Dependencies
- `be-macro-exception` - for validation (Assert)
- `commons-collections4` - for collection utilities
- `spring-context` - for `@Component` annotation

## Key Classes

| Class | Type | Purpose |
|-------|------|---------|
| `StatisticsCalculator` | Component | Mean, median, weighted average, percentile, trend calculations |
| `TrendDirection` | Enum | INCREASED, DECREASED, STABLE |

## StatisticsCalculator Methods
- `calculateMean(List<? extends Number>)` - arithmetic mean
- `calculateMedian(List<? extends Number>)` - median value
- `calculateWeightedAverage(Map<? extends Number, Double>)` - weighted average
- `calculatePercentile(List<? extends Number>, double)` - nth percentile
- `calculateTrend(double current, double previous)` - percentage change
- `calculateTrendDirection(double change)` - trend direction from change value

## Consumers
- `be-macro-widget` (via `BaseWidgetProvider.stats`)
- `be-macro-dora` (via `LeadTimeCalculator`, `RecoveryTimeCalculator`)
- `be-macro-bottleneck-core` (via `BottleneckMathCalculator`)
