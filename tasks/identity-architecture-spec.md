# be-macro-identity — Spring Security Bounded Context Architecture Spec

> **Yazar:** Architect (GLM-5.2)  
> **Tarih:** 2026-07-14  
> **Durum:** DESIGN — Implementation bekliyor  
> **Implementasyon:** Daha ucuz model (DeepSeek V4 Free vb.) tarafından yapılacak  

---

## 1. Mevcut Durum Analizi (Neden Yeni Modül?)

### Mevcut Sorunlar

| Sorun | Açıklama | Etki |
|-------|----------|------|
| **Ters modül bağımlılığı** | `be-macro-access.AuthorizationAspect` → `com.bemacro.server.security.AuthenticatedUser` import ediyor | Feature module, server module'e bağımlı — modül izolasyonu broken |
| **Security kodu server'da** | `SecurityConfig`, `JwtClaimMappingFilter`, `JitUserProvisioningService`, `AuthenticatedUser` — hepsi `be-macro-server` içinde | Server deployable, bounded context değil — yeniden kullanılamaz, test edilemez |
| **Keycloak adapter organization'da** | `KeycloakAdminClientConfig`, `KeycloakUserProvisioningAdapter` `be-macro-organization` içinde | Organization modülü Keycloak'a coupled — identity concern sızdırılmış |
| **Fragile SecurityConfig** | İki filter chain'den biri `antMatcher("/nonexistent-path-to-disable")` ile disable ediliyor | String-based, kırılgan, prod'da açık unutulabilir |
| **Capability check no-op** | `capIds.stream().anyMatch(capId -> true)` her zaman `true` döner | Authorization bypass — her role her capability'yi geçiyor |
| **ControllerAdvice gap** | Organization/access modüllerinde `@RestControllerAdvice` yok | 403 exception'ları 500'e düşüyor |
| **null scope passthrough** | `AuthorizationAspect` orgId/teamId'yi her zaman `null` geçiriyor | Sadece GLOBAL scope roller çalışıyor, subtree/org scope pas geçiliyor |

### Mevcut Dosya Dağılımı (yorulmuş)

```
be-macro-server/src/main/java/com/bemacro/server/
├── config/
│   ├── SecurityConfig.java          ← TAŞINACAK
│   ├── WebConfig.java               ← TAŞINACAK
│   └── MessageSourceConfig.java      ← KALIYOR (server concern)
├── security/
│   ├── AuthenticatedUser.java       ← TAŞINACAK (identity-model'e)
│   ├── JwtClaimMappingFilter.java   ← TAŞINACAK
│   ├── JitUserProvisioningService.java ← TAŞINACAK
│   └── ProvisioningStatus.java      ← TAŞINACAK

be-macro-organization/src/main/java/com/bemacro/organization/
└── infrastructure/adapter/keycloak/
    ├── KeycloakAdminClientConfig.java ← TAŞINACAK
    ├── KeycloakUserProvisioningAdapter.java ← TAŞINACAK
    └── (KeycloakUserProvisioningPort.java) ← PORT KALACAK, adapter taşınacak
```

---

## 2. Hedef Mimari

### Yeni Bounded Context: `be-macro-identity`

```
com.bemacro.identity/
├── domain/
│   └── valueobject/
│       └── SecurityMode.java          ← enum: PERMIT_ALL, JWT
├── application/
│   ├── port/
│   │   ├── input/
│   │   │   └── UserProvisioningService.java  ← JIT provisioning use case
│   │   └── output/
│   │       ├── KeycloakUserProvisioningPort.java  ← (organization'dan taşınır)
│   │       └── LocalUserRepositoryPort.java       ← organization User entity'sine erişim
│   └── service/
│       └── JitProvisioningService.java  ← JIT logic (provision/link/update)
├── infrastructure/
│   ├── config/
│   │   ├── SecurityFilterChainConfig.java   ← tek chain, profile-based
│   │   ├── OAuth2ResourceServerConfig.java  ← JWT decoder
│   │   ├── CorsConfig.java                  ← merkezi CORS
│   │   └── KeycloakAdminClientConfig.java   ← Keycloak admin client bean
│   ├── adapter/
│   │   ├── keycloak/
│   │   │   └── KeycloakUserProvisioningAdapter.java ← (organization'dan taşınır)
│   │   ├── web/
│   │   │   └── JwtClaimMappingFilter.java   ← JWT → CurrentUser mapping
│   │   └── persistence/
│   │       └── LocalUserRepositoryAdapter.java ← LocalUserRepositoryPort impl
│   └── advice/
│       └── IdentityControllerAdvice.java   ← 401/403 handler
└── docs/
    └── SCOPE.md
```

### Yeni Model Modül: `be-macro-identity-model`

```
com.bemacro.identity.model/
└── security/
    ├── CurrentUser.java          ← interface: getId(), getSubject(), getEmail(), getDisplayName()
    ├── CurrentUserProvider.java  ← interface: getCurrentUser() → Optional<CurrentUser>
    └── SecurityMode.java         ← enum: PERMIT_ALL, JWT
```

### Neden `-model` Modülü?

```
be-macro-access → AuthenticatedUser import ediyor (şu an server'dan)
be-macro-identity → AuthenticatedUser'ı implement ediyor
```

Çözüm: `CurrentUser` interface'i `be-macro-identity-model`'e konur.  
- `be-macro-access` → `be-macro-identity-model` (sadece interface)  
- `be-macro-identity` → `be-macro-identity-model` (implement eder)  
- Ters bağımlılık kalkar. Feature module, server'a bağımlı olmaz.

---

## 3. Modül Bağımlılık Diyagramı (Hedef)

```
                    be-macro-identity-model  (lightweight - sadece interface'ler)
                       ↑           ↑
                       │           │
          be-macro-access        be-macro-identity
          (authorization)        (authentication/security)
                ↓                      ↓
          be-macro-organization    be-macro-organization
          (port: org/team/user)   (port: user provisioning)
                ↓
          be-macro-domain, be-macro-exception, be-macro-common
```

### Bağımlılık Kuralları

| Modül | Bağımlı Oldukları | Bağımlı Olanlar |
|-------|-------------------|-----------------|
| `be-macro-identity-model` | `be-macro-common` (sadece) | `be-macro-identity`, `be-macro-access`, `be-macro-server` |
| `be-macro-identity` | `be-macro-identity-model`, `be-macro-organization`, `be-macro-exception`, `be-macro-common` | `be-macro-server` |
| `be-macro-access` | `be-macro-identity-model`, `be-macro-organization`, `be-macro-exception`, `be-macro-common` | `be-macro-server` |
| `be-macro-organization` | `be-macro-domain`, `be-macro-exception`, `be-macro-common` | `be-macro-identity`, `be-macro-access` |

**Kural:** `be-macro-identity` ve `be-macro-access` BİRBİRİNE bağımlı DEĞİL. İkisi de `be-macro-identity-model` üzerinden `CurrentUser` paylaşır.

---

## 4. Port Sözleşmeleri (Cross-Module Contracts)

### 4.1. `LocalUserRepositoryPort` (be-macro-identity → be-macro-organization)

```java
// YER: be-macro-identity/application/port/output/
// AMA: be-macro-organization'daki UserRepository'yi kullanır
// ÇÖZÜM: Organization modülünde bu portu expose eden bir adapter olacak

public interface LocalUserRepositoryPort {
    Optional<UserSnapshot> findByKeycloakSubject(String keycloakSubject);
    Optional<UserSnapshot> findByEmail(String email);
    UserSnapshot save(UserSnapshot user);
}
```

```java
// YER: be-macro-identity-model/security/
// UserSnapshot — lightweight DTO, organization User entity'sine bağımlı değil

public record UserSnapshot(
    UUID id,
    String email,
    String fullName,
    String keycloakSubject,
    String provisioningStatus,
    String source,
    String status
) {}
```

**Implementasyon:** `be-macro-organization` modülünde `LocalUserRepositoryAdapter` bu portu implement eder, `UserRepository` üzerinden gerçek veriye erişir.

### 4.2. `KeycloakUserProvisioningPort` (be-macro-identity içinde kalır)

```java
// YER: be-macro-identity/application/port/output/
// Aynı port, sadece yeri değişir — organization'dan identity'ye taşınır

public interface KeycloakUserProvisioningPort {
    String createUser(String email, String displayName);
    void enableUser(String keycloakSubject);
    void disableUser(String keycloakSubject);
    void sendRequiredAction(String keycloakSubject, String action);
}
```

**Implementasyon:** `KeycloakUserProvisioningAdapter` `be-macro-identity` içinde, Keycloak Admin Client ile konuşur.

### 4.3. `CurrentUser` / `CurrentUserProvider` (be-macro-identity-model)

```java
// YER: be-macro-identity-model/security/

public interface CurrentUser {
    UUID getId();
    String getSubject();   // Keycloak sub
    String getEmail();
    String getDisplayName();
}

public interface CurrentUserProvider {
    Optional<CurrentUser> getCurrentUser();
}
```

**Implementasyon:** `be-macro-identity` içinde `SecurityContextCurrentUserProvider` — `SecurityContextHolder`'dan okur.

**Kullanıcı:** `be-macro-access.AuthorizationAspect` artık `CurrentUserProvider` inject eder, `AuthenticatedUser`'a cast ETMEZ.

### 4.4. Organization Modülü'nden Çıkacak Dosyalar

| Dosya | Nereye Taşınır | Neden |
|-------|----------------|-------|
| `KeycloakAdminClientConfig.java` | `be-macro-identity/infrastructure/config/` | Identity concern |
| `KeycloakUserProvisioningAdapter.java` | `be-macro-identity/infrastructure/adapter/keycloak/` | Identity concern |
| `KeycloakUserProvisioningPort.java` | `be-macro-identity/application/port/output/` | Identity port |

**Organization modülünde YENİ dosya:**  
`LocalUserRepositoryAdapter implements LocalUserRepositoryPort` — identity'nin user provisioning portu için organization user verisine erişim sağlar.

---

## 5. Spring Security Best Practices — Checklist

### 5.1. Filter Chain Yapısı

**MEVCUT SORUN:** İki filter chain, biri `antMatcher("/nonexistent-path-to-disable")` ile disable. Fragile.

**HEDEF:** Profil bazlı yapı. Sadece aktif profile'in chain'i yüklenir.

```
@Profile("permit-all") → PermitAllSecurityConfig   (anyRequest().permitAll())
@Profile("jwt")        → JwtSecurityConfig          (OAuth2 Resource Server + JWT)
```

**Configuration:**
- `application.properties`: `spring.profiles.active=${SECURITY_MODE:permit-all}`
- `application-jwt.properties`: JWT issuer URI, clock skew, etc.
- `application-permit-all.properties`: boş (permitAll default)

### 5.2. JWT Validation

**HEDEF:** NimbusJwtDecoder issuer validation + clock skew tolerance

```
- JwtDecoder bean → NimbusJwtDecoder.withIssuerLocation(issuerUri)
- Clock skew: 60 seconds
- Token validation: exp, nbf, issuer
- No custom filter for validation — Spring OAuth2 Resource Server built-in
```

### 5.3. Method-Level Security

**HEDEF:** `@EnableMethodSecurity` aktif

```java
@Configuration
@EnableMethodSecurity(prePostEnabled = true)
```

- `@PreAuthorize("hasAuthority('...')")` — controller method'larında
- Veya `@RequirePermission` (custom annotation, access modülünden) — mevcut pattern korunur

### 5.4. Exception Handling

**HEDEF:** Proper 401/403 handling

```
- AuthenticationEntryPoint → 401 (unauthenticated)
- AccessDeniedHandler → 403 (forbidden)
- Her ikisi de ErrorDetails formatında response döner
- BaseControllerAdvice bu exception'ları yakalar (sadece identity namespace'inde)
```

### 5.5. CORS

**HEDEF:** Merkezi, configurable

```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    // allowedOrigins: configurable (dev: localhost:5173, prod: specific domains)
    // allowedMethods: GET, POST, PUT, DELETE, OPTIONS
    // allowedHeaders: Authorization, Content-Type
    // allowCredentials: true
    // maxAge: 3600
}
```

### 5.6. Security Headers

```
- X-Content-Type-Options: nosniff
- X-Frame-Options: DENY
- X-XSS-Protection: 0 (modern браузerlar, CSP tercih edilir)
- Cache-Control: no-store, no-cache
- Strict-Transport-Security: max-age=31536000 ( HTTPS altında)
- Content-Security-Policy: (Faz 2)
```

### 5.7. Session Management

```
SessionCreationPolicy.STATELESS — JWT, server-side session yok
```

### 5.8. Current User Access

**HEDEF:** `CurrentUserProvider` abstraction

```java
// be-macro-identity-model
public interface CurrentUserProvider {
    Optional<CurrentUser> getCurrentUser();
}

// be-macro-identity implementation
@Component
public class SecurityContextCurrentUserProvider implements CurrentUserProvider {
    // SecurityContextHolder.getContext().getAuthentication() → CurrentUser
}
```

**Kural:** Hiçbir controller veya service doğrudan `SecurityContextHolder`'a erişmez. `CurrentUserProvider` üzerinden erişir.

### 5.9. Audit Events

```
- AuthenticationSuccessEvent → audit log
- AuthenticationFailureEvent → audit log + rate limit consideration
- AuthorizationDeniedEvent → audit log
```

### 5.10. Keycloak Admin Client

```
- Credentials: config üzerinden, env var ile
- Connection pool: Keycloak Admin Client built-in
- Timeout: configurable
- SSL: HTTPS production'da zorunlu
```

---

## 6. Implementasyon Spec — Dosya Bazında

### 6.1. YENİ MODÜL: `be-macro-identity-model`

#### `pom.xml`
```xml
<!-- SADECE: lombok, jackson-annotations (varsa) -->
<!-- BE-MACRO-COMONG bağımlılığı OK -->
<!-- Spring/JPA bağımlılığı YASAK -->
```

#### `CurrentUser.java`
```java
package com.bemacro.identity.model.security;

import java.util.UUID;

public interface CurrentUser {
    UUID getId();
    String getSubject();
    String getEmail();
    String getDisplayName();
}
```

#### `CurrentUserProvider.java`
```java
package com.bemacro.identity.model.security;

import java.util.Optional;

public interface CurrentUserProvider {
    Optional<CurrentUser> getCurrentUser();
}
```

#### `UserSnapshot.java`
```java
package com.bemacro.identity.model.security;

import java.util.UUID;

public record UserSnapshot(
    UUID id,
    String email,
    String fullName,
    String keycloakSubject,
    String provisioningStatus,
    String source,
    String status
) {}
```

#### `SecurityMode.java`
```java
package com.bemacro.identity.model.security;

public enum SecurityMode {
    PERMIT_ALL,
    JWT
}
```

---

### 6.2. YENİ MODÜL: `be-macro-identity`

#### `pom.xml` bağımlılıkları:
```xml
<!-- Spring Security -->
<dependency>spring-boot-starter-security</dependency>
<dependency>spring-boot-starter-oauth2-resource-server</dependency>

<!-- Keycloak Admin Client -->
<dependency>keycloak-admin-client</dependency>
<dependency>resteasy-client</dependency> <!-- Keycloak AC transitive -->

<!-- Internal -->
<dependency>be-macro-identity-model</dependency>
<dependency>be-macro-organization</dependency>
<dependency>be-macro-exception</dependency>
<dependency>be-macro-common</dependency>
```

#### Dosya listesi (implementasyon için):

| # | Dosya | Açıklama | Kaynak |
|---|-------|----------|--------|
| I1 | `SecurityFilterChainConfig.java` | Profil bazlı security config | Yeni — mevcut SecurityConfig'i değiştirir |
| I2 | `OAuth2ResourceServerConfig.java` | JwtDecoder bean | Yeni |
| I3 | `CorsConfig.java` | Merkezi CORS config | Yeni — mevcut WebConfig'ten ayrılır |
| I4 | `KeycloakAdminClientConfig.java` | Keycloak admin client bean | **TAŞINIR** (organization'dan) |
| I5 | `KeycloakUserProvisioningPort.java` | Port interface | **TAŞINIR** (organization'dan) |
| I6 | `KeycloakUserProvisioningAdapter.java` | Keycloak Admin API impl | **TAŞINIR** (organization'dan) |
| I7 | `LocalUserRepositoryPort.java` | User verisine erişim portu | Yeni |
| I8 | `JitProvisioningService.java` | JIT provisioning logic | **TAŞINIR** (server'dan, geliştirilerek) |
| I9 | `JwtClaimMappingFilter.java` | JWT → CurrentUser mapping | **TAŞINIR** (server'dan, geliştirilerek) |
| I10 | `SecurityContextCurrentUserProvider.java` | CurrentUserProvider impl | Yeni |
| I11 | `IdentityControllerAdvice.java` | 401/403 handler | Yeni |
| I12 | `IdentityErrorCode.java` | Identity error codes | Yeni |
| I13 | `docs/SCOPE.md` | Module scope doc | Yeni |

#### I1: `SecurityFilterChainConfig.java` — Detay Spec

```
YER: infrastructure/config/
ANNOTATION: @Configuration
BEAN: SecurityFilterChain
PROFILE: @Profile("jwt") — JWT chain aktif

LOGIC:
  - cors(customCorsConfig)
  - csrf(disable) — stateless API
  - sessionManagement(STATELESS)
  - authorizeHttpRequests:
      - /actuator/health, /actuator/info → permitAll
      - /api/v1/authorization/simulate, /api/v1/authorization/check → authenticated (self-protected)
      - anyRequest → authenticated
  - oauth2ResourceServer(jwt → jwtDecoder())
  - exceptionHandling:
      - authenticationEntryPoint → 401 ErrorDetails
      - accessDeniedHandler → 403 ErrorDetails
  - addFilterBefore(jwtClaimMappingFilter, BearerTokenAuthenticationFilter)
  - securityHeaders:
      - xssProtection disable
      - frameOptions DENY
      - contentTypeOptions nosniff
      - cacheControl no-store

AYRI BEAN (aynı class veya ayri class):
  @Profile("permit-all") → permitAll chain (anyRequest().permitAll())
```

#### I8: `JitProvisioningService.java` — Detay Spec

```
YER: application/service/
LOGIC (mevcut JitUserProvisioningService'teki gibi ama port üzerinden):
  1. localUserRepository.findByKeycloakSubject(subject)
     → varsa: update email/displayName if changed → save
  2. localUserRepository.findByEmail(email)
     → varsa: setKeycloakSubject → provisioningStatus=LINKED → save
  3. yoksa: new UserSnapshot → provisioningStatus=PROVISIONED → save
  4. Keycloak Admin Client'e user create/enable gerekirse → keycloakUserProvisioningPort
     — DB transaction DIŞINDA çağrı (retry + provisioningStatus ile tutarlılık)
```

#### I11: `IdentityControllerAdvice.java` — Detay Spec

```
YER: infrastructure/advice/
ANNOTATION: @RestControllerAdvice(basePackages = "com.bemacro.identity")
EXTENDS: BaseControllerAdvice
HANDLERS:
  - AuthenticationException → 401 ErrorDetails
  - AccessDeniedException → 403 ErrorDetails
  - UnauthorizedException → 401
  - ForbiddenException → 403
```

---

### 6.3. DEĞİŞECEK DOSYALAR (Mevcut)

#### `be-macro-access` — `AuthorizationAspect.java`

**MEVCUT:**
```java
// import com.bemacro.server.security.AuthenticatedUser;  ← SERVER'A BAĞIMLI
principal instanceof AuthenticatedUser authenticatedUser → ...
```

**HEDEF:**
```java
// import com.bemacro.identity.model.security.CurrentUserProvider;
// import com.bemacro.identity.model.security.CurrentUser;
// CurrentUserProvider inject edilir
// provider.getCurrentUser() → if present → check capability
// security.mode check artık YOK — profile bazlı, JWT profile'da zaten authenticated
```

#### `be-macro-access` — `AuthorizationEvaluator.java`

**MEVCUT SORUN:**
```java
boolean hasCapability = capIds.stream().anyMatch(capId -> true); // NO-OP
```

**HEDEF:**
```java
// capabilityKey → AccessCapabilityRepository.findByKey(capabilityKey)
// capIds.contains(matchedCapability.getId())
// Yani: gerçek capability key eşleştirmesi yap
```

#### `be-macro-access` — `pom.xml`

**Ekle:**
```xml
<dependency>
    <groupId>com.bemacro</groupId>
    <artifactId>be-macro-identity-model</artifactId>
    <version>${project.version}</version>
</dependency>
```

#### `be-macro-organization` — Silinecek dosyalar

```
infrastructure/adapter/keycloak/KeycloakAdminClientConfig.java → SİL (identity'ye taşındı)
infrastructure/adapter/keycloak/KeycloakUserProvisioningAdapter.java → SİL (identity'ye taşındı)
application/port/output/KeycloakUserProvisioningPort.java → SİL (identity'ye taşındı)
```

#### `be-macro-organization` — Eklenecek

```
infrastructure/adapter/identity/LocalUserRepositoryAdapter.java
  implements LocalUserRepositoryPort (from be-macro-identity)
  → delegates to UserRepository (existing)
  → maps User entity to UserSnapshot
```

#### `be-macro-server` — Silinecek dosyalar

```
config/SecurityConfig.java → SİL (identity'ye taşındı)
security/AuthenticatedUser.java → SİL (identity-model'e taşındı)
security/JwtClaimMappingFilter.java → SİL (identity'ye taşındı)
security/JitUserProvisioningService.java → SİL (identity'ye taşındı)
security/ProvisioningStatus.java → SİL (identity'ye taşındı)
```

#### `be-macro-server` — Değişecek

```
config/WebConfig.java → CORS kısmı IdentityCorsConfig'a taşınır, WebConfig sadece MVC concerns
pom.xml → be-macro-identity bağımlılığı ekle
```

#### Parent `pom.xml`

```xml
<!-- <modules> bölümüne ekle -->
<module>be-macro-identity-model</module>
<module>be-macro-identity</module>

<!-- <dependencyManagement> bölümüne ekle -->
<dependency>
    <groupId>com.bemacro</groupId>
    <artifactId>be-macro-identity-model</artifactId>
    <version>${project.version}</version>
</dependency>
<dependency>
    <groupId>com.bemacro</groupId>
    <artifactId>be-macro-identity</artifactId>
    <version>${project.version}</version>
</dependency>
```

---

## 7. Implementasyon Sırası (Bağımlılık)

```
1. be-macro-identity-model (önce — herkes buna bağımlı)
   ├── pom.xml
   ├── CurrentUser.java
   ├── CurrentUserProvider.java
   ├── UserSnapshot.java
   └── SecurityMode.java

2. parent pom.xml güncelle (module'leri ekle + dependencyManagement)

3. be-macro-identity (ikinci — model'e bağımlı)
   ├── pom.xml
   ├── SecurityFilterChainConfig (profile-based, tek chain)
   ├── OAuth2ResourceServerConfig (JwtDecoder)
   ├── CorsConfig (centralized)
   ├── KeycloakAdminClientConfig (taşır)
   ├── KeycloakUserProvisioningPort (taşır)
   ├── KeycloakUserProvisioningAdapter (taşır)
   ├── LocalUserRepositoryPort (yeni)
   ├── JitProvisioningService (taşır + geliştir)
   ├── JwtClaimMappingFilter (taşır + CurrentUserProvider kullan)
   ├── SecurityContextCurrentUserProvider (yeni)
   ├── IdentityControllerAdvice (yeni)
   └── SCOPE.md

4. be-macro-organization (üçüncü — identity portu implement)
   ├── LocalUserRepositoryAdapter (yeni — LocalUserRepositoryPort impl)
   ├── KeycloakAdminClientConfig SİL
   ├── KeycloakUserProvisioningAdapter SİL
   ├── KeycloakUserProvisioningPort SİL
   └── pom.xml: identity-model bağımlılığı YOK (identity → organization)

5. be-macro-access (dördüncü)
   ├── AuthorizationAspect: AuthenticatedUser → CurrentUserProvider
   ├── AuthorizationEvaluator: capability key eşleştirme düzelt
   └── pom.xml: identity-model bağımlılığı ekle

6. be-macro-server (son)
   ├── SecurityConfig SİL
   ├── AuthenticatedUser SİL
   ├── JwtClaimMappingFilter SİL
   ├── JitUserProvisioningService SİL
   ├── ProvisioningStatus SİL
   ├── WebConfig: CORS kısmını kaldır
   └── pom.xml: be-macro-identity bağımlılığı ekle

7. Organization/Access ControllerAdvice'ları ekle
   ├── OrganizationControllerAdvice (organization namespace)
   └── AccessControllerAdvice (access namespace)
```

---

## 8. Acceptance Criteria

### 8.1. Functional

- [ ] `security.mode=jwt` → JWT ile gelen isteklerde authentication çalışır
- [ ] `security.mode=permit-all` → tüm endpoint'ler açık
- [ ] JIT provisioning: ilk JWT isteğinde user otomatik oluşur
- [ ] `@RequirePermission` annotation JWT modunda enforcement yapar
- [ ] 401 → ErrorDetails formatında response
- [ ] 403 → ErrorDetails formatında response
- [ ] `CurrentUserProvider.getCurrentUser()` → authenticated user döner

### 8.2. Architectural

- [ ] `be-macro-access` → `be-macro-server` bağımlılığı yok (ters bağımlılık kalktı)
- [ ] `be-macro-access` → `be-macro-identity-model` bağımlılığı var (sadece interface)
- [ ] `be-macro-identity` ve `be-macro-access` birbirine bağımlı değil
- [ ] Security kodu `be-macro-server`'da yok
- [ ] Keycloak kodu `be-macro-organization`'da yok
- [ ] `antMatcher("/nonexistent-path")` pattern YOK
- [ ] Profile bazli config (`@Profile("jwt")`, `@Profile("permit-all")`)

### 8.3. Bug Fixes

- [ ] Capability key eşleştirmesi gerçekten çalışıyor (no-op fix)
- [ ] ControllerAdvice organization/access namespace'lerinde aktif (403 → 500 YOK)
- [ ] Raw RuntimeException → BeMacroException (OrganizationService)

### 8.4. Config

- [ ] `application-jwt.properties`: issuer URI, clock skew, keycloak admin config
- [ ] `application-permit-all.properties`: minimal/empty
- [ ] `spring.profiles.active=${SECURITY_MODE:permit-all}`
- [ ] Production: stacktrace/message kapalı

---

## 9. Dosya Toplamı

| Kategori | Count |
|----------|-------|
| Yeni modül (`be-macro-identity-model`) | 5 dosya |
| Yeni modül (`be-macro-identity`) | 13 dosya |
| Taşınan dosyalar | 7 dosya |
| Silinen dosyalar | 9 dosya |
| Değişen dosyalar | 6 dosya |
| Yeni ControllerAdvice'lar | 2 dosya |
| **Toplam** | ~42 dosya işlemi |

---

## 10. DeepSeek / Ucuz Model İçin Implementation Prompt

> Bu spec, aşağıdaki prompt ile bir ucuz modele verilerek implementasyon yaptırılır:

```
BE-MACRO-IDENTITY MODULE IMPLEMENTATION SPEC

Read the file: tasks/identity-architecture-spec.md (yukarıdaki doküman)

Implement ALL files described in section "6. Implementasyon Spec — Dosya Bazında"
following the order in section "7. Implementasyon Sırası"

Rules:
- Follow hexagonal architecture (4 layers: presentation, application, domain, infrastructure)
- Use Lombok (@Getter, @Setter, @RequiredArgsConstructor)
- Use Apache Commons StringUtils/CollectionUtils (NOT raw null checks)
- Use BeMacroException hierarchy (NOT RuntimeException)
- Use Assert for validation
- NO comments unless explaining WHY (business logic)
- Use MapStruct for mappers
- Follow existing code patterns from be-macro-organization module

Start with step 1 (be-macro-identity-model) and proceed sequentially.
After each step, verify that the parent pom.xml is updated.
```