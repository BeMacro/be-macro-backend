# be-macro-identity — Identity & Security Bounded Context

> Son güncelleme: 2026-07-14

---

## 1. Modül Kimliği

| Alan | Değer |
|------|-------|
| **Ne yapar** | Spring Security configuration, JWT/OAuth2 resource server, Keycloak JIT provisioning, CurrentUser abstraction |
| **Kimin için** | be-macro-access (CurrentUserProvider), be-macro-server (runtime) |
| **Olmazsa ne olur** | Security kodu server'da dağınık, ters modül bağımlılıkları, fragile config |

---

## 2. Sorumluluklar

- Spring Security filter chain configuration (profile-based: permit-all / jwt)
- OAuth2 Resource Server + JWT validation (NimbusJwtDecoder)
- JIT user provisioning (first JWT request → local user upsert)
- Keycloak Admin Client integration (create/enable/disable users)
- CurrentUser / CurrentUserProvider abstraction
- Centralized CORS configuration
- Security headers (X-Frame-Options, X-Content-Type-Options, Cache-Control)
- 401 / 403 exception handling (AuthenticationEntryPoint, AccessDeniedHandler)

## 3. Sorumluluk DIŞI

- Authorization / RBAC / composite rules (be-macro-access)
- Organization/Team/User CRUD (be-macro-organization)
- @RequirePermission annotation enforcement (be-macro-access)
- Session management (stateless only — no server-side sessions)

---

## 4. Bağımlılıklar

### Bu modül şunlara bağımlı:
| Modül | Neden |
|-------|-------|
| `be-macro-identity-model` | CurrentUser, CurrentUserProvider, UserSnapshot |
| `be-macro-organization` | LocalUserRepositoryPort → UserRepository |
| `be-macro-exception` | BeMacroException hierarchy |
| `be-macro-common` | ApiResponse |

### Bu modüle bağımlı olan:
| Modül | Neden |
|-------|-------|
| `be-macro-server` | Runtime deployment |

**ÖNEMLİ:** `be-macro-access` `be-macro-identity`'ye DEĞİL, `be-macro-identity-model`'e bağımlı (sadece interface'ler).

---

## 5. Temel Sözleşmeler

### CurrentUser / CurrentUserProvider (identity-model)
```java
interface CurrentUser { UUID getId(); String getSubject(); String getEmail(); String getDisplayName(); }
interface CurrentUserProvider { Optional<CurrentUser> getCurrentUser(); }
```

### LocalUserRepositoryPort (identity → organization)
```java
interface LocalUserRepositoryPort {
    Optional<UserSnapshot> findByKeycloakSubject(String);
    Optional<UserSnapshot> findByEmail(String);
    UserSnapshot save(UserSnapshot);
}
```

### KeycloakUserProvisioningPort (identity internal)
```java
interface KeycloakUserProvisioningPort {
    String createUser(String email, String displayName);
    void enableUser(String keycloakSubject);
    void disableUser(String keycloakSubject);
    void sendRequiredAction(String keycloakSubject, String action);
}
```

---

## 6. Karar Haritası

| Senaryo | Bu modül mü? | Neden |
|---------|-------------|-------|
| JWT validate etmek | Evet | OAuth2 Resource Server |
| Kullanıcı JIT provision | Evet | JitProvisioningService |
| Keycloak'ta user create | Evet | KeycloakUserProvisioningPort |
| CurrentUser almak | Evet | CurrentUserProvider |
| Yetki kontrolü | Hayır | be-macro-access |
| User CRUD | Hayır | be-macro-organization |

---

## 7. Security Profiles

| Profile | Filter Chain | Açıklama |
|---------|-------------|----------|
| `permit-all` | `permitAllFilterChain` | Tüm endpoint'ler açık (dev mode) |
| `jwt` | `jwtFilterChain` | OAuth2 Resource Server + JWT + JIT provisioning |