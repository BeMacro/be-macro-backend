# be-macro-integration-jenkins - Module Scope

## Purpose
Jenkins CI/CD adapter. Implements `IntegrationCicdPort` from `be-macro-integration-core`.

## What This Module Does
- Connects to Jenkins REST API
- Fetches jobs, builds, pipeline runs, and changeset data
- Maps Jenkins-specific data to shared CI/CD DTOs (PipelineRunResponse, DeploymentResponse)

## What This Module Does NOT Do
- Does NOT define port interfaces
- Does NOT store data
- Does NOT handle SCM operations (Jenkins is CI/CD only)
