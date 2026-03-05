# be-macro-dora-model - Module Scope

## Purpose
Shared DTOs and enums for DORA metrics, used by modules that need DORA types without depending on the full DORA module.

## What This Module Does
- Defines `CicdPlatform` enum (GITHUB_ACTIONS, GITLAB_CI, AZURE_PIPELINES, BITBUCKET_PIPELINES, JENKINS)
- Defines `DeploymentStatus` enum
- Defines `DoraMetricLevel` enum (ELITE, HIGH, MEDIUM, LOW)
- Provides `DeploymentDto` and related shared DTOs

## What This Module Does NOT Do
- Does NOT contain DORA calculation logic
- Does NOT contain widget providers
- Does NOT contain JPA entities
