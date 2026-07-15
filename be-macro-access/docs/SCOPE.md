# be-macro-access — Authorization Module

> Son güncelleme: 2026-07-14

---

## 1. Modül Kimliği

| Alan | Değer |
|------|-------|
| **Ne yapar** | Capability-based role management, role assignment with subtree inheritance, composite rule engine with typed AST, authorization explain/simulate |
| **Kimin için** | All modules needing access control, organization module for role integration |
| **Olmazsa ne olur** | No authorization enforcement, no custom roles, no composite rules |

---

## 2. Sorumluluklar

- Capability kataloğu yönetimi (seed + custom)
- Sistem rolleri (5 adet) ve custom rol CRUD
- RoleAssignment (USER/TEAM principal, GLOBAL/ORG/TEAM scope)
- Authorization evaluator: direct scope → subtree → org → global → default deny
- `@RequirePermission` annotation + AOP enforcement
- Tenant izolasyonu (org scoping)
- Composite rule engine (tipli AST, DENY_OVERRIDES)
- AuthorizationDecision explain modeli
- Simulator endpoint (production evaluator ile aynı)

## 3. Sorumluluk DIŞI

- Authentication (Keycloak/login — bu modül sadece authorization)
- User/Organization/Team management (be-macro-organization)
- External authorization systems (jCasbin, OpenFGA)
- Süreli/validity-based membership
- PermissionOverride tablosu
- Keycloak Groups entegrasyonu

---

## 4. Bağımlılıklar

### Bu modül şunlara bağımlı:
| Modül | Neden |
|-------|-------|
| `be-macro-organization` | Organization, Team, User domain entities |
| `be-macro-exception` | Exception framework |
| `be-macro-common` | ApiResponse, PageResponse |

### Bu modüle bağımlı olan:
| Modül | Neden |
|-------|-------|
| `be-macro-server` | Runtime dependency |

---

## 5. Authorization Precedence

```
1. Composite DENY (evaluator)
2. Direct scope role ALLOW
3. Subtree-inherited role ALLOW
4. Organization role ALLOW
5. Global role ALLOW
6. Composite ALLOW
7. Default DENY
```

Çelişkide DENY kazanır. Ayrı PermissionOverride tablosu yok.

---

## 6. Karar Haritası

| Senaryo | Bu modül mü? | Neden |
|---------|-------------|-------|
| Kullanıcının yetkisini kontrol etmek | Evet | AuthorizationService.check() |
| Custom rol oluşturmak | Evet | Role CRUD API |
| Composite rule yazmak | Evet | Rule engine |
| Keycloak'tan kullanıcı oluşturmak | Hayır | Faz A - server module |
| Takım ağacını yönetmek | Hayır | be-macro-organization |
