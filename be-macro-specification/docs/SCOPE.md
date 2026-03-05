# be-macro-specification - Module Scope

## Purpose
Specification/work item analysis engine — analyzes Jira/Azure Boards data to produce flow metrics, cycle time, backlog health, and sprint insights.

## What This Module Does
- Collects work items from specification platforms (Jira, Azure Boards)
- Runs specification analysis lifecycle
- Produces 20+ widget providers: phase distribution, flow time, sprint summary, backlog health, defect analysis, estimation accuracy, etc.
- Calculates flow metrics: cycle time, lead time, throughput, flow efficiency
- Detects stuck items, zombie items, ping-pong patterns, regression

## What This Module Does NOT Do
- Does NOT handle git/commit analysis (that's `be-macro-git`)
- Does NOT handle DORA metrics (that's `be-macro-dora`)
- Does NOT define widget framework (that's `be-macro-widget`)
- Does NOT define shared DTOs (those are in `be-macro-specification-model`)

## Dependencies
- `be-macro-widget` - widget framework
- `be-macro-integration-core` - specification port interfaces
- `be-macro-specification-model` - shared DTOs and enums

## Key Patterns
- Widget namespace: `SPECIFICATION.*` (e.g., `SPECIFICATION.PHASE_DISTRIBUTION`)
- Widget providers extend `AbstractSpecificationWidgetProvider` (extends `BaseWidgetProvider`)
