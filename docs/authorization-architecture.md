# Authorization Architecture

> Son güncelleme: 2026-07-14

---

## Authorization Precedence (Evaluator Chain)

```
Request → check(capabilityKey, userId, orgId, teamId)
  │
  ├── 1. Composite DENY (aktif kurallar, DENY_OVERRIDES)
  │     └── Matched → DENY (kısa devre)
  │
  ├── 2. Direct scope role ALLOW (USER assignment, exact scope match)
  │     ├── GLOBAL scope
  │     ├── ORGANIZATION scope
  │     └── TEAM scope (direct)
  │
  ├── 3. Subtree-inherited role ALLOW (TEAM scope, ancestor match)
  │     └── Closure table üzerinden ancestor sorgusu
  │
  ├── 4. Composite ALLOW (eğer role ALLOW matched ise, composite override kontrol)
  │     └── Composite DENY matched → override
  │
  ├── 5. Composite ALLOW (fallback — rol ataması yoksa ama composite ALLOW varsa)
  │
  └── 6. Default DENY
```

## Extension Points (Faz 2/3)

### Faz 2 — Versioned Team Membership
- Şu an: current-state membership (active olanlar)
- Extension: `team_memberships`'e `valid_from`/`valid_until` eklenir
- Evaluator: `evaluateAt(timestamp)` overload'ı eklenir
- Migration: mevcut satırlara `valid_from=created_at, valid_until=NULL` set edilir
- Risk: closure table'ın point-in-time sorgusu performansı (materialized path düşünülebilir)

### Faz 2 — RULE_REFERENCE AST Node
- Şu an: recursive rule chain yasak (cycle riski)
- Extension: `RULE_REFERENCE` node tipi eklenir
- Guard: publish'te cycle detection (topolojik sort)
- Risk: cyclic dependency detection maliyeti

### Faz 3 — SCIM / Directory Sync
- Şu an: `external_id`, `source`, `ExternalIdentity` tablosu hazır
- Extension: SCIM server endpoint'leri + scheduled sync connector
- Guard: SCIM patch conflict resolution (last-write-wins + audit)
- Risk: SCIM PATCH/idempotency

### Faz 3 — Row-Level Security
- Şu an: application-level org scoping
- Extension: PostgreSQL RLS policies on all tables
- Guard: RLS + application dual enforcement (defense in depth)
- Risk: connection pooling + RLS context switching overhead

## Security Model Kararları

| Karar | Gerekçe |
|-------|---------|
| In-house evaluator (jCasbin/OpenFGA yok) | Spring+jCasbin production kanıtı yok; domain tabloları source of truth |
| Tipli AST (CEL/SpEL/Groovy yok) | Güvenlik: reflection/IO yasak, operator seti sınırlı |
| DENY_OVERRIDES (PERMIT_OVERRIDES yok) | Security-first: herhangi bir DENY tüm ALLOW'ları ezer |
| Ayrı PermissionOverride tablosu yok | İstisnalar: USER'a dar kapsamlı custom rol veya composite DENY rule |
| Keycloak Groups kullanılmaz | Team modeli çok daha zengin (tree + overlay); senkronizasyon ek yük |
| WorkforceType membership'te (user'da değil) | Aynı user farklı org'larda farklı workforce type'a sahip olabilir |

## Modül Bağımlılıkları

```
be-macro-server
  ├── be-macro-organization  (org/team/user domain)
  └── be-macro-access        (authorization enforcement)
        └── be-macro-organization  (port ile, entity import'suz)
```

`be-macro-access`, `be-macro-organization`'a yalnızca `OrganizationQueryPort` üzerinden bağlanır — doğrudan entity/JPA import'u yok.
