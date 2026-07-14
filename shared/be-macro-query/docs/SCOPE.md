# be-macro-query - Module Scope

## Purpose
Dynamic query building infrastructure — provides reusable predicate builders and filter operators for JPA queries across modules.

## What This Module Does
- Provides string, numeric, date, and boolean operators for dynamic filtering
- Provides predicate builders for JPA Criteria API
- Supports complex filter compositions (AND, OR, nested)

## What This Module Does NOT Do
- Does NOT contain module-specific queries or repositories
- Does NOT contain business logic
