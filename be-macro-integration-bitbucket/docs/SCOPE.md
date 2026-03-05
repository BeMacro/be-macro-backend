# be-macro-integration-bitbucket - Module Scope

## Purpose
Bitbucket platform adapter. Implements `IntegrationScmPort` and `IntegrationCicdPort` from `be-macro-integration-core`.

## What This Module Does
- Connects to Bitbucket API
- Fetches workspaces, repositories, pull requests, reviews
- Fetches Bitbucket Pipelines runs and deployments
- Handles App Password authentication and token validation

## What This Module Does NOT Do
- Does NOT define port interfaces (those are in `be-macro-integration-core`)
- Does NOT store data
- Does NOT contain analysis or business logic
