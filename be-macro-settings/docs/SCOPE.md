# be-macro-settings - Module Scope

## Purpose
Development analysis settings management — global and per-analysis configuration for thresholds, rule overrides, and analysis parameters.

## What This Module Does
- Manages global development settings
- Provides settings CRUD operations
- Exposes settings ports for other modules to query

## What This Module Does NOT Do
- Does NOT define shared DTOs (those are in `be-macro-settings-model`)
- Does NOT contain analysis logic
