# be-macro-bottleneck-core - Module Scope

## Purpose
Bottleneck detection framework — defines rules, evaluation engine, and widget infrastructure for identifying engineering bottlenecks across modules.

## What This Module Does
- Defines `BottleneckMetricPort` for cross-module metric data access
- Defines `BottleneckDefinitionProvider` for rule registration
- Provides `RuleEvaluationService` — the central engine that evaluates all registered rules
- Provides rule management (atomic + composite rules, thresholds, overrides)
- Provides 4+ widget providers: health score, severity summary, bottleneck list, affected items
- Provides `AbstractBottleneckWidgetProvider` base class
- Provides `BottleneckMathCalculator` for bottleneck-specific calculations

## What This Module Does NOT Do
- Does NOT contain module-specific bottleneck rules (e.g., git bottleneck rules live in `be-macro-git`)
- Does NOT contain module-specific data access — uses ports
- Does NOT define widget framework (that's `be-macro-widget`)

## Dependencies
- `be-macro-widget` - widget framework
- `be-macro-settings` - rule overrides and thresholds
- `be-macro-exception` - error handling

## Key Patterns
- Widget namespace: `BOTTLENECK.*`
- Rule providers implement `BottleneckDefinitionProvider` in their respective modules
- Data flows through `BottleneckWidgetDataPort` — each module provides its own adapter
