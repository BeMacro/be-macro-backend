# be-macro-specification-model - Module Scope

## Purpose
Shared DTOs and enums for specification analysis, used by modules that need specification types without depending on the full specification module.

## What This Module Does
- Defines `AnalysisPlatform` enum (JIRA, AZURE_BOARDS)
- Defines `PhaseType` enum and work item phase mappings
- Provides `SpecificationAnalysisRequest/Response` DTOs
- Provides shared specification metric DTOs

## What This Module Does NOT Do
- Does NOT contain analysis logic or services
- Does NOT contain JPA entities or repositories
