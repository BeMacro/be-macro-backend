# be-macro-organization — Module Scope

> Son güncelleme: 2026-07-14

## Purpose
Organization, team, user management — multi-tenant organizational hierarchy with overlay groups.

## What This Module Does
- Manages organizations (create, update, archive, delete) with slug/type/status
- Manages organization membership (N org/user, org başına rol + workforce type)
- Invite flow (token-based, role targeting)
- Manages teams and team memberships with tree hierarchy (closure table)
- Manages team overlay groups (TeamGroup) for cross-cutting analysis
- Manages users and user profiles with Keycloak JIT provisioning support
- Handles organizational hierarchy and subtree-scoped access control
- Provides audit logging for membership changes

## What This Module Does NOT Do
- Does NOT handle authentication (Keycloak/OAuth2 — server module)
- Does NOT handle authorization enforcement (be-macro-access)
- Does NOT contain analysis logic
- Does NOT contain integration logic
