# be-macro-git - Module Scope

## Purpose
Git/development analysis engine — collects raw git data (commits, PRs, reviews) and produces widgets, metrics, and bottleneck analysis.

## What This Module Does
- Collects commits via JGit and pull requests via SCM integrations
- Runs development analysis lifecycle (create, run, reset, delete)
- Produces 20+ widget providers: commit summary, PR health, review quality, cycle time, collaboration, code volume
- Implements bottleneck detection rules (high churn, oversized PRs, knowledge islands, etc.)
- Provides `DevelopmentAnalysisSettingsService` for per-analysis configuration
- Registers `CodeVolumeWidgetData` as domain-specific WidgetData subtype via Jackson config

## What This Module Does NOT Do
- Does NOT handle DORA metrics (that's `be-macro-dora`, bridged via `DevelopmentAnalysisQueryPort`)
- Does NOT handle specification/work item analysis (that's `be-macro-specification`)
- Does NOT define widget framework (that's `be-macro-widget`)
- Does NOT define bottleneck framework (that's `be-macro-bottleneck-core`)

## Dependencies
- `be-macro-widget` - widget framework
- `be-macro-bottleneck-core` - bottleneck detection framework
- `be-macro-integration-core` - SCM port interfaces
- `be-macro-settings` - analysis settings
- `be-macro-scheduler` - scheduled analysis tasks
- `be-macro-query` - dynamic query building
- `be-macro-widget-export` - export support

## Key Patterns
- Widget namespace: `GIT.*` (e.g., `GIT.COMMIT_SUMMARY_SCORECARD`)
- Widget providers extend `AbstractGitWidgetProvider` (extends `BaseWidgetProvider`)
- Bottleneck providers implement `BottleneckDefinitionProvider`
