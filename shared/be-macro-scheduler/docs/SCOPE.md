# be-macro-scheduler - Module Scope

## Purpose
Scheduled task infrastructure — provides abstractions for registering and executing periodic tasks across modules.

## What This Module Does
- Provides scheduler registration and management
- Provides base classes for scheduled task definitions
- Handles cron expression parsing and task lifecycle

## What This Module Does NOT Do
- Does NOT contain module-specific scheduled jobs (those are defined in each module)
- Does NOT contain business logic
