# be-macro-integration-gitlab - Module Scope

## Purpose
GitLab platform adapter. Implements `IntegrationScmPort` and `IntegrationCicdPort` from `be-macro-integration-core`.

## What This Module Does
- Connects to GitLab API
- Fetches projects, merge requests, reviews, commits
- Fetches CI pipelines, environments, and deployments
- Handles PAT authentication and token validation

## What This Module Does NOT Do
- Does NOT define port interfaces (those are in `be-macro-integration-core`)
- Does NOT store data
- Does NOT contain analysis or business logic
