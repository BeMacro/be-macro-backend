# Faz 1 — Organization / Team / User / Authorization Planı (NİHAİ)

> Branch: `feature/org-team-authorization-phase1`
> Bu plan; ChatGPT araştırma konuşması + 3 paralel sektör araştırması (SEI platformları, B2B SaaS yetkilendirme, multi-tenancy/identity) + ürün sahibinin kararlarıyla netleşmiş halidir.
> **Bu repo backend'dir** — frontend ekranları (team graph UI, rule builder UI, simulator UI) ayrı repo planıdır; buradaki API'ler o ekranları besleyecek şekilde tasarlanır.

---

## Verilen Kararlar (ürün sahibi onaylı)

| Konu | Karar | Gerekçe |
|---|---|---|
| Takım hiyerarşisi | **Tek-parent TREE + overlay gruplama** (DAG YOK) | Hiçbir rakip DAG kullanmıyor; DAG roll-up'ta çift sayım üretir. Insource/outsource kesişimi overlay gruplarla + çoklu üyelikle çözülür — sektörde olmayan farklılaştırıcı |
| Rol modeli | **Sistem rolleri + custom rol + composite rule engine** | Ürün kararı: güçlü organizasyon/yetki yapısı ürünün farklılaştırıcısı olacak. Custom rol capability kataloğundan derlenir; composite rule engine tipli AST ile (aşağıda guardrail'ler) |
| Scoped yetki | **Subtree-kalıtımlı takım rolleri** | "4 kırılımlı takım lideri altındaki takımları yönetir/metriklerini görür, kardeş dalları göremez" senaryosu — closure table ile tek sorgu |
| Yetki motoru | **jCasbin/OpenFGA YOK** — in-house evaluator zinciri, port arkasında | Spring+jCasbin ölçekli production kanıtı yok; domain tabloları source of truth, projection senkronu gereksiz katman |
| Explain | **Faz 1'de** — decision explanation + simulator gerçek evaluator üzerinden | Composite rule varsa açıklanabilirlik zorunlu; hiçbir rakipte yok, enterprise satışta güçlü |
| Süreli membership | **YOK** — current-state + append-only audit log | Ürün sahibi onayı: "süreli membership olmasa da olur" |
| Versioned team membership (point-in-time metrik atfı) | **Faz 2 adayı — öneri: metrik tarihçesi büyümeden alınsın** (net karar bekliyor) | Yalnız DX yapıyor; reorg-proof metrikler bir metrik platformu için en değerli farklılaştırıcı. Şimdi ucuz, sonra pahalı |
| Keycloak | Tek realm + **Organizations** özelliği (KC 26), JIT provisioning | Realm-per-tenant ölçek sorunu yok; team modeli asla Keycloak Groups'a taşınmaz |
| Directory sync (LDAP/SCIM/Entra/SAML) | **Faz 3** — yalnız şema hijyeni şimdi | external_id + source + soft-delete + sabit slug = SCIM-ready, sıfıra yakın maliyet |

---

## Domain Modeli (özet)

### Organization & Membership
```
Organization: id, name, slug (sabit), type, status, description, createdBy, archivedAt
OrganizationMembership: id, organizationId, userId, roleCode, workforceType, status, title, source, externalId, joinedAt
  - GitHub modeli: bir user N org'a üye, org başına rol
  - workforceType (EMPLOYEE/CONTRACTOR/OUTSOURCED/CONSULTANT/PARTNER/EXTERNAL) membership'te — user'da DEĞİL
  - aktif duplicate: partial unique index; silme yerine ARCHIVED
MembershipAuditLog: append-only (event, actor, occurredAt, before/after)
```

### User & Identity
```
User: id (kendi UUID PK), keycloakSubject (unique, external ref — asla FK hedefi değil),
      email, displayName, avatarUrl, status, provisioningStatus, source
UserIdentity (mevcut): git/Jira kimlikleri — login user'dan ayrı contributor kavramı korunur
ExternalIdentity: userId, providerType (Faz 1: KEYCLOAK), externalSubject — Faz 3 sync hazırlığı
```

### Team — tree + overlay
```
Team: id, organizationId, name, slug (sabit), parentTeamId (TEKİL), type, workforceModel,
      status, description, externalReferenceId (import eşleşme anahtarı — DX kalıbı),
      source, archivedAt
TeamAncestors (mevcut closure table): korunur — subtree yetki sorgularının ve roll-up'ın temeli
TeamMembership: teamId, userId, membershipType (PRIMARY/SECONDARY/CONTRIBUTOR/MANAGER/OBSERVER/EXTERNAL), status
  - çoklu üyelik: kullanıcı N takımda, katkısı her birine sayılır (LinearB/Sleuth kalıbı)
  - MANAGER tipi yetki VERMEZ — yetki role assignment'tan gelir

TeamGroup (YENİ — overlay gruplama, farklılaştırıcı):
  id, organizationId, name, slug, kind (WORKFORCE/GUILD/VENDOR/CUSTOM), description
TeamGroupMember: groupId, teamId  — bir takım N grupta
  - Raporlama ağacını ETKİLEMEZ; metrik toplulaştırmasında ikinci eksen
  - Insource/Outsource/Vendor-X kesişen analizi burada yapılır (çift sayım yok: ağaç roll-up temiz kalır)
```

### Authorization
```
Capability: key (unique: organization.manage_members, team.update, team.metric.read,
            role.manage, rule.publish, authorization.simulate ...), resourceType, action, description
Role: id, organizationId (nullable → global sistem rolü), name, description, systemRole (silinemez), status
  - Seed sistem rolleri: ORGANIZATION_OWNER, ORGANIZATION_ADMIN, TEAM_LEAD, MEMBER, VIEWER
  - Custom rol: capability kataloğundan seçilerek oluşturulur (API üzerinden CRUD)
RoleCapability: roleId, capabilityId  (yalnız ALLOW — rol seviyesinde DENY yok; DENY composite rule'un işi)
RoleAssignment: roleId, principalType (USER/TEAM), principalId,
                scopeType (GLOBAL/ORGANIZATION/TEAM), scopeId, grantedBy, grantedAt
  - TEAM scope'lu atama SUBTREE'ye kalıtır (closure table üzerinden):
    "X takımına TEAM_LEAD" = X ve tüm alt takımlarında lead yetkileri
```

### Composite Rule Engine (tipli, güvenli)
```
AuthorizationPolicySet: id, organizationId, name, combiningAlgorithm (DENY_OVERRIDES default), status
AuthorizationRule: id, policySetId, name, capabilityId, effect (ALLOW/DENY), priority,
                   conditionTree (JSONB — tipli AST), status (DRAFT/ACTIVE/INACTIVE/ARCHIVED),
                   version, createdBy, publishedBy, publishedAt
AST node'ları: ALL / ANY / NOT / CONDITION (RULE_REFERENCE Faz 2 — cycle riski, ilk sürümde yok)
Operator kataloğu: EQ, NOT_EQ, IN, NOT_IN, CONTAINS, EXISTS, GT/GTE/LT/LTE, BETWEEN,
                   IS_MEMBER_OF, HAS_ROLE, IN_SUBTREE_OF, RELATION_DEPTH_LTE, IN_TEAM_GROUP
Context allowlist: subject.* (id, organizationIds, teamIds, roles, workforceType),
                   resource.* (type, organizationId, teamId, classification),
                   relationship.* (depth, path), environment.* (currentTime)
Guardrail'ler (pazarlıksız):
  - Kendi tipli AST interpreter'ımız — CEL/SpEL/JS/Groovy/reflection/IO YOK
  - Operator-tip uyumu + context allowlist publish'te validate edilir
  - Derinlik/karmaşıklık limiti + değerlendirme timeout'u
  - Aktif rule overwrite edilmez: yeni version; rollback desteklenir
  - Örnek hedef senaryo: "workforceType=OUTSOURCED VE resource.classification=INTERNAL → repository.admin DENY"
```

### Değerlendirme sırası (dokümante, sabit)
```
1. Composite DENY (aktif, geçerli)
2. Direct scope role ALLOW (assignment scope'unda)
3. Subtree-inherited role ALLOW (ancestor'daki TEAM scope assignment)
4. Organization role ALLOW
5. Global role ALLOW
6. Composite ALLOW
7. Default DENY
Çelişkide DENY kazanır. Ayrı PermissionOverride tablosu YOK — kullanıcı bazlı istisna,
USER'a atanmış dar kapsamlı custom rol (ALLOW) veya composite DENY rule ile çözülür.
AuthorizationDecision: allowed, matchedRule/Role, matchedScope, inheritedFromTeam, reason
  → explain endpoint'i ve simulator AYNI evaluator'ı kullanır (sahte simulator yok).
```

---

## İş Kırılımı

### Faz A — Kimlik altyapısı (Keycloak)
- [ ] docker-compose'a Keycloak 26 + realm export (Organizations aktif); dev kurulum dokümantasyonu
- [ ] `be-macro-server`: OAuth2 Resource Server, `security.mode=permit-all|jwt` geçiş bayrağı, JWT claim mapping (sub/email/name)
- [ ] V35: `users`a keycloak_subject (unique), provisioning_status, source; `external_identities` tablosu
- [ ] JIT provisioning: ilk doğrulanmış istekte local user upsert (idempotent)
- [ ] `KeycloakUserProvisioningPort` + Admin Client adapter (create/enable/disable/required-action) — DB transaction DIŞINDA çağrı, provisioning_status + retry ile tutarlılık

### Faz B — Organization & Membership
- [ ] V36: organizations'a slug/type/status/description/created_by/archived_at; organization_memberships; users.role + employment_type → membership'e backfill + drop; membership_audit_log
- [ ] Domain: OrganizationMembership, WorkforceType; org archive
- [ ] Org oluşturma use case'i: org + owner membership + default sistem rolleri bağlama + audit + domain event
- [ ] Davet akışı (token + expiry + hedef rol; kabul → membership)
- [ ] API: `/api/v1/organizations/{id}/members` CRUD (ApiResponse/PageResponse standardı)

### Faz C — Team tree + overlay gruplar
- [ ] V37: teams'e slug (sabit), external_reference_id, status/archived_at, source; team_groups + team_group_members; team_memberships'e membership_type
- [ ] Cycle-check: yazma anında transaction içi ancestor kontrolü + CHECK constraint; closure table güncelleme gözden geçirmesi
- [ ] Team archive (metrik tarihçesi korunur); OrganizationLevel korunur (dokunulmaz)
- [ ] TeamGroup CRUD + gruba takım ekleme/çıkarma API'leri
- [ ] Ancestor/descendant/subtree endpoint'leri (pagination)
- [ ] Metrik toplulaştırma tarafına grup ekseni için port sözleşmesi (widget provider'lar Faz 2'de tüketir)

### Faz D — `be-macro-access` çekirdeği
- [ ] Yeni modül iskeleti (hexagonal) + `docs/SCOPE.md`
- [ ] V38: capabilities (seed katalog), roles (5 sistem rolü seed, silinemez), role_capabilities, role_assignments — idempotent seed'ler, unique index'ler
- [ ] Custom rol CRUD API (capability seçerek; sistem rolleri korumalı)
- [ ] RoleAssignment API (USER/TEAM principal; GLOBAL/ORG/TEAM scope)
- [ ] Evaluator: direct scope → subtree kalıtım (closure table sorgusu) → org → global → default deny (composite entegrasyonu Faz E'de eklenir)
- [ ] `AuthorizationService` portu (`check/require`) + `@RequirePermission` annotation + AOP (self-invocation guard test edilir)
- [ ] Mevcut org/team/user controller'larına enforcement
- [ ] Tenant izolasyonu: organization_id scoping + cross-tenant erişim (ID enumeration) security testleri
- [ ] Organization verisine erişim portu (access → organization, modül import'u YOK — DORA→Git kalıbı)

### Faz E — Composite rule engine + explain + simulator
- [ ] V39: authorization_policy_sets, authorization_rules (AST JSONB, version, status)
- [ ] Tipli AST model + validator (operator-tip uyumu, context allowlist, derinlik limiti) + interpreter (timeout)
- [ ] Yaşam döngüsü: draft → validate → simulate → publish (yeni version) → rollback/disable; version history
- [ ] Evaluator zincirine CompositeRuleEvaluator entegrasyonu (DENY_OVERRIDES)
- [ ] AuthorizationDecision explain modeli; `POST /api/v1/authorization/simulate` ve `/explain` — gerçek evaluator, read-only, kendisi de capability korumalı
- [ ] Rule API'leri: policy-sets & rules CRUD + `/validate` `/simulate` `/publish` `/rollback/{version}`

### Faz G — Test, audit, dokümantasyon
- [ ] Audit: org/membership/team/group/rol/assignment/rule publish/Keycloak provisioning → actor/action/resource/before/after/correlationId
- [ ] Unit: cycle reddi, duplicate membership, default-deny, subtree kalıtımı (4 seviye lider senaryosu), kardeş dala erişememe, custom rol capability çözümü, AST validator/interpreter (tip uyumsuzluğu, derinlik limiti, DENY_OVERRIDES), outsource-DENY örnek senaryosu, JIT idempotency, import diff hesabı
- [ ] Integration (Testcontainers PG; test öncesi `JAVA_HOME`=JDK21): migration'lar temiz DB'de, closure/CTE sorguları, REST security (401/403, cross-tenant, arşivli entity'de yasak işlem), simulator=production evaluator eşdeğerliği
- [ ] `be-macro-organization/docs/SCOPE.md` güncelle; `be-macro-access/docs/SCOPE.md` yaz; authorization precedence + Faz 2/3 extension point architecture note

---

## Faz 1 Definition of Done
- Build + tüm testler yeşil; migration'lar temiz PostgreSQL'de çalışıyor
- Keycloak login → JWT → JIT local user; API'den kullanıcı oluşturma (Keycloak+local tutarlı)
- Org membership (N org/user, org başına rol + workforce type) + davet akışı çalışıyor
- Team tree + archive + sabit slug/external_reference_id + overlay gruplar çalışıyor; cycle engelleniyor
- Subtree-scoped roller çalışıyor: takım lideri kendi kırılımını yönetir/görür, kardeş dalları göremez
- Custom rol oluşturulabiliyor; sistem rolleri korunuyor
- Composite rule: validate/simulate/publish/rollback çalışıyor; DENY, rol ALLOW'unu eziyor; explain gerçek evaluator'dan
- Tüm org/team/user/access endpoint'leri default-deny enforcement altında; cross-tenant sızıntı testleri geçiyor
- CSV import dry-run/preview/apply stable-ID eşleşmesiyle çalışıyor
- Audit kayıtları oluşuyor; SCOPE.md'ler + architecture note güncel

## Faz 2 Adayları (kod yazılmadı, extension point dokümante)
- **Versioned team membership** (point-in-time metrik atfı — ÖNERİ: metrik tarihçesi büyümeden alınmalı, karar bekliyor)
- Team-group ekseninin widget/metrik provider'larına tam entegrasyonu
- LinearB-tarzı confidence-scored identity auto-merge
- PG Row-Level Security hardening; RULE_REFERENCE node'u; alan bazlı import field-ownership
- Domain capture / SSO enforcement

## Faz 3
SCIM server/client, LDAP/Active Directory/Entra sync, SAML (Keycloak broker üzerinden), connector framework + yönetim UI'ı.

## Kapsam DIŞI (kalıcı kararlar)
Çok-parent yapısal DAG, jCasbin/OpenFGA/CEL, süreli (valid_from/until) membership, allocation percentage, ayrı PermissionOverride tablosu, Keycloak Groups'un team modeli olarak kullanımı.
