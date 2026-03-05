# be-macro-integration-azure-specification - Module Scope

## Purpose
Azure DevOps Boards adapter. Implements `IntegrationSpecificationPort` from `be-macro-integration-core`.

## What This Module Does
- Connects to Azure DevOps REST API for Boards
- Fetches projects, teams, boards, board configurations, work items, sprints, iterations
- Maps Azure-specific work item data to shared specification DTOs

## What This Module Does NOT Do
- Does NOT handle Azure Repos/Pipelines (that's `be-macro-integration-azure-scm`)
- Does NOT define port interfaces
- Does NOT store data
