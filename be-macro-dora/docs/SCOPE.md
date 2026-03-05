# be-macro-dora - Module Scope

## Purpose
DORA metrics engine — calculates the four key DORA metrics (Deployment Frequency, Lead Time for Changes, Change Failure Rate, Failed Deployment Recovery Time) and produces widgets.

## What This Module Does
- Collects deployment data from CI/CD integrations
- Calculates 4 DORA metrics with level classification (Elite, High, Medium, Low)
- Produces 14 widget providers: scorecards, trend charts, breakdown charts, deployment tables
- Uses `DevelopmentAnalysisQueryPort` to bridge git data via native SQL (no git module dependency)
- Provides `LeadTimeCalculator` and `RecoveryTimeCalculator` with StatisticsCalculator

## What This Module Does NOT Do
- Does NOT import `be-macro-git` directly (uses SQL bridge via query port)
- Does NOT handle git/commit analysis
- Does NOT handle specification analysis
- Does NOT define shared DTOs (those are in `be-macro-dora-model`)

## Dependencies
- `be-macro-widget` - widget framework
- `be-macro-dora-model` - shared DTOs and enums
- `be-macro-datasource-model` - IntegrationCategory, SCMType

## Key Patterns
- Widget namespace: `DORA.*` (e.g., `DORA.DEPLOYMENT_FREQUENCY_SCORECARD`)
- Widget providers extend `AbstractDoraWidgetProvider` (extends `BaseWidgetProvider`)
- CI/CD platforms: GITHUB_ACTIONS, GITLAB_CI, AZURE_PIPELINES, BITBUCKET_PIPELINES, JENKINS
