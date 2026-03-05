# be-macro-integration-github - Module Scope

## Purpose
GitHub platform adapter. Implements `IntegrationScmPort` and `IntegrationCicdPort` from `be-macro-integration-core`.

## What This Module Does
- Connects to GitHub API (REST + GraphQL)
- Fetches repositories, pull requests, reviews, commits
- Fetches GitHub Actions workflow runs and deployments
- Handles OAuth/PAT authentication and token validation
- Maps GitHub-specific data to shared integration DTOs

## What This Module Does NOT Do
- Does NOT define port interfaces (those are in `be-macro-integration-core`)
- Does NOT store data (no JPA entities)
- Does NOT contain analysis or business logic
- Does NOT handle other SCM platforms

## Dependencies
- `be-macro-integration-core` - port interfaces and shared DTOs
- `be-macro-exception` - error handling
- `be-macro-integration-github-model` - GitHub-specific shared DTOs

## Rules
1. All data mapping must output shared DTOs from `integration-core/presentation/model/`
2. GitHub-specific DTOs stay in this module, never leak to consumers
