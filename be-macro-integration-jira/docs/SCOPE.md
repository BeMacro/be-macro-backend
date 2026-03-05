# be-macro-integration-jira - Module Scope

## Purpose
Jira platform adapter. Implements `IntegrationSpecificationPort` from `be-macro-integration-core`.

## What This Module Does
- Connects to Jira REST API (Cloud and Server)
- Fetches projects, boards, sprints, issues (work items), issue types, priorities
- Maps Jira-specific data to shared specification DTOs

## What This Module Does NOT Do
- Does NOT define port interfaces
- Does NOT store data
- Does NOT contain analysis or business logic
