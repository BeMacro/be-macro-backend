# be-macro-integration-azure-scm - Module Scope

## Purpose
Azure DevOps SCM adapter. Implements `IntegrationScmPort` and `IntegrationCicdPort` from `be-macro-integration-core`.

## What This Module Does
- Connects to Azure DevOps REST API
- Fetches organizations, projects, repositories, pull requests, reviews
- Fetches Azure Pipelines runs, environments, and deployments
- Handles PAT authentication and token validation

## What This Module Does NOT Do
- Does NOT handle Azure Boards/Work Items (that's `be-macro-integration-azure-specification`)
- Does NOT define port interfaces (those are in `be-macro-integration-core`)
- Does NOT store data
