# Faz 1 İlerleme Takip — `feature/org-team-authorization-phase1`

> **Son güncelleme:** 2026-07-14
> **Aktif branch:** `feature/org-team-authorization-phase1`

---

## Identity Refactoring (2026-07-14)

> Identity/security kodu `be-macro-server` ve `be-macro-organization`'dan ayrıştırılarak
> yeni `be-macro-identity` modülüne taşındı. Amaç: `be-macro-access`'in `be-macro-server`'a
> olan döngüsel bağımlılığını kırmak ve security katmanını test edilebilir bir modüle çıkarmak.

### Yeni Modüller

- **`be-macro-identity-model`** — Domain portu ve DTO'lar (saf sözleşme modülü)
- **`be-macro-identity`** — Security config, JIT provisioning, CurrentUser provider

### Server → Identity Taşınan Dosyalar

- `SecurityConfig`
- `JwtClaimMappingFilter`
- `JitUserProvisioningService`
- `AuthenticatedUser`
- `ProvisioningStatus`

### Organization → Identity Taşınan Dosyalar

- `KeycloakAdminClientConfig`
- `KeycloakUserProvisioningAdapter`
- `KeycloakUserProvisioningPort`

### Server'dan Silinen Dosyalar

- `SecurityConfig`, `AuthenticatedUser`, `JwtClaimMappingFilter`,
  `JitUserProvisioningService`, `ProvisioningStatus`, `WebConfig`
  (artık identity modülünde)

### Yeni Eklenen Dosyalar

- `LocalUserRepositoryPort` (identity-model) — local user lookup sözleşmesi
- `LocalUserRepositoryAdapter` (organization) — port implementasyonu
- `SecurityContextCurrentUserProvider` (identity) — `SecurityContextHolder` adapter
- `IdentityAuthenticationEntryPoint` (identity) — 401 handler
- `IdentityAccessDeniedHandler` (identity) — 403 handler
- `CorsConfig` (identity) — CORS soyutlaması
- `OrganizationControllerAdvice` (organization) — org'özel hata yakalama
- `AccessControllerAdvice` (access) — access modülü özel hata yakalama

### Bug Fix'ler

- Capability key no-op bug düzeltildi — `findCapabilityIdsByRoleId()` artık gerçek key
  eşleştirmesi yapıyor
- `OrganizationService` içindeki raw `RuntimeException` framework exception'ı ile değiştirildi
- `JitProvisioningTest` yeni identity yapısına göre yeniden yazıldı

### Mimari Sonuç

- **Döngüsel bağımlılık kırıldı:** `be-macro-access` artık `be-macro-server`'a bağımlı değil
- Security kodu tek modülde toplandı → test edilebilirlik arttı
- `be-macro-organization` Keycloak implementation detayından kurtuldu
- `application.properties` profili `spring.profiles.active=${SECURITY_MODE:permit-all}`
  ile çalışır durumda

---

## Progress Overview

| Faz | İlerleme | Durum |
|-----|----------|-------|
| **A** — Keycloak & JIT | 95% | 🟢 |
| **B** — Org & Membership | 90% | 🟢 |
| **C** — Team Tree + Overlay | 90% | 🟢 |
| **D** — `be-macro-access` | 95% | 🟢 |
| **E** — Rule Engine | 95% | 🟢 |
| **G** — Test & Audit | 50% | 🟡 |
| **Toplam** | **~85%** | 🟢 |

---

## Son Durum (Detaylı)

### Faz A — Keycloak & JIT (95%)
| # | Task | Durum |
|---|------|-------|
| A1 | docker-compose Keycloak 26 + realm export | ✅ |
| A2 | OAuth2 Resource Server + security.mode switch | ✅ |
| A3 | JWT claim mapping (sub/email/name) | ✅ |
| A4 | V35: user upgrade + external_identities | ✅ |
| A5 | JIT provisioning (idempotent upsert) | ✅ |
| A6 | Keycloak Admin Client adapter | ✅ |

### Faz B — Organization & Membership (90%)
| # | Task | Durum |
|---|------|-------|
| B1-B4 | V36 migration (org fields, membership, audit_log) | ✅ |
| B5 | Domain: OrganizationMembership + WorkforceType | ✅ |
| B6 | Org oluşturma (slug/type/description/createdBy) | ✅ |
| B7 | Org archive/unarchive | ✅ |
| B8 | Invite service (skeleton) | 🟡 |
| B9 | API: `/orgs/{id}/members` CRUD | ✅ |

### Faz C — Team Tree + Overlay (90%)
| # | Task | Durum |
|---|------|-------|
| C1-C3 | V37 migration (team fields, groups, membership_type) | ✅ |
| C4 | Cycle detection (updateParent) | ✅ |
| C5 | Closure table güncelleme (buildAncestors yeniden) | ✅ |
| C6 | Team archive + subtree archive | ✅ |
| C7 | OrganizationLevel korunur | ✅ |
| C8 | TeamGroup CRUD API | ✅ |
| C9 | Subtree/descendant endpoint'leri | ✅ |
| C10 | Grup ekseni port sözleşmesi | 🔴 Faz 2 |

### Faz D — be-macro-access (95%)
| # | Task | Durum |
|---|------|-------|
| D0 | Modül iskeleti + SCOPE.md | ✅ |
| D1 | V38: capabilities seed + roles + assignments | ✅ |
| D2 | Custom rol CRUD API | ✅ (sistem rolleri korumalı) |
| D3 | RoleAssignment API | ✅ |
| D4 | Evaluator: direct → subtree → org → global → deny | ✅ |
| D5 | AuthorizationService (check/require) | ✅ |
| D6 | @RequirePermission + AOP (permit-all safe) | ✅ |
| D7 | Controller enforcement (tüm controller'lar) | ✅ |
| D8 | Tenant izolasyonu (test yazıldı) | ✅ |
| D9 | Organization veri portu (native query) | ✅ |

### Faz E — Composite Rule Engine (95%)
| # | Task | Durum |
|---|------|-------|
| E1 | V39: policy_sets + rules (JSONB) | ✅ |
| E2 | Tipli AST modeli | ✅ |
| E3 | AST validator | ✅ |
| E4 | AST interpreter (timeout) | ✅ |
| E5 | Rule lifecycle (draft → publish → rollback) | ✅ |
| E6 | CompositeRuleEvaluator zincir entegrasyonu | ✅ |
| E7 | AuthorizationDecision explain modeli | ✅ |
| E8-E9 | Simulate/Explain API | ✅ |
| E10 | Rule API'leri | ✅ |

### Faz G — Test & Audit (50%)
| # | Task | Durum |
|---|------|-------|
| G1 | Audit altyapısı (membership_audit_log) | ✅ |
| G2 | Unit: cycle detection | ✅ (TeamServiceCycleTest) |
| G3 | Unit: duplicate membership | 🟡 |
| G4 | Unit: default-deny | ✅ (AuthorizationEvaluatorTest) |
| G5 | Unit: subtree inheritance (4-level) | ✅ |
| G6 | Unit: custom role capability | ✅ |
| G7 | Unit: AST validator/interpreter | ✅ |
| G8 | Unit: outsource-DENY scenario | ✅ (composite override test) |
| G9 | Unit: JIT idempotency | ✅ (JitProvisioningTest) |
| G10-G13 | Integration tests (Testcontainers) | 🟡 (skeleton + @Disabled) |
| G14 | org SCOPE.md güncelle | ✅ |
| G15 | access SCOPE.md yaz | ✅ |
| G16 | Architecture note | ✅ |

---

## Eksikler (Minor)

- `findCapabilityIdsByRoleId()` capability key eşleştirmesi bypass ediliyor — gerçek key match eklenmeli
- Invite service tamamlanmalı (token store + expiry)
- Integration test'ler Testcontainers ile aktifleştirilmeli
- TeamGroup metrik port sözleşmesi Faz 2'ye ertelendi

---

## Migration Sırası (Test Edildi)
```
V22 → V23 → V35 → V36 → V37 → V38 → V39
```

## Toplam İstatistik
- **Yeni modül:** 1 (be-macro-access)
- **Yeni dosya:** ~80
- **Değişen dosya:** ~25
- **Unit test:** 4 test class, ~20 test method
- **Integration test skeleton:** 3 test class
