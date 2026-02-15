# Be-Macro Organization Module

Bu modül, organizasyon yapısı, kullanıcı yönetimi ve takım hiyerarşisi için geliştirilmiş bir Spring Boot modülüdür.

## Mimari

Modül **Clean Architecture** prensipleriyle tasarlanmıştır:

```
com.bemacro.organization
├── domain/
│   ├── entity/          # Domain entity'leri
│   ├── enums/           # Enum tipleri
│   └── exception/       # Domain-specific exception'lar
├── application/
│   ├── service/         # Application service'leri
│   └── port/output/     # Repository interface'leri (ports)
├── infrastructure/
│   └── adapter/persistence/  # JPA implementasyonları (adapters)
└── presentation/
    ├── controller/      # REST controller'lar
    ├── dto/             # Request/Response DTO'lar
    ├── mapper/          # MapStruct mapper'lar
    └── advice/          # Exception handler'lar
```

---

## Domain Modelleri

### User (Kullanıcı)

Sistemdeki kullanıcıları temsil eder.

| Alan | Tip | Açıklama |
|------|-----|----------|
| `id` | UUID | Benzersiz kimlik |
| `email` | String | E-posta adresi (unique) |
| `fullName` | String | Tam isim |
| `avatarUrl` | String | Profil fotoğrafı URL'i |
| `role` | Role | Sistem rolü (ADMIN, LEAD, MEMBER) |
| `employmentType` | EmploymentType | Çalışma tipi |
| `vendorName` | String | Vendor adı (contractor/outsourced için) |
| `status` | UserStatus | Kullanıcı durumu (ACTIVE, INACTIVE) |
| `identities` | Set<String> | Kullanıcı kimlikleri (GitHub username vb.) |

```java
@Entity
@Table(name = "users")
public class User extends BaseEntity {
    private String email;
    private String fullName;
    private String avatarUrl;
    private Role role;
    private EmploymentType employmentType;
    private String vendorName;
    private UserStatus status;
    private Set<String> identities;  // @ElementCollection
}
```

### Organization (Organizasyon)

Şirket veya organizasyon yapısını temsil eder.

| Alan | Tip | Açıklama |
|------|-----|----------|
| `id` | UUID | Benzersiz kimlik |
| `name` | String | Organizasyon adı |
| `levels` | List<OrganizationLevel> | Organizasyon seviyeleri |

```java
@Entity
@Table(name = "organizations")
public class Organization extends BaseEntity {
    private String name;
    private List<OrganizationLevel> levels;  // @OrderBy("levelIndex ASC")
}
```

### OrganizationLevel (Organizasyon Seviyesi)

Organizasyon içindeki hiyerarşik seviyeleri temsil eder (örn: Departman, Bölüm, Takım).

| Alan | Tip | Açıklama |
|------|-----|----------|
| `id` | UUID | Benzersiz kimlik |
| `organization` | Organization | Bağlı olduğu organizasyon |
| `name` | String | Seviye adı |
| `levelIndex` | Integer | Seviye sırası (0-based) |
| `description` | String | Açıklama |

```java
@Entity
@Table(name = "organization_levels")
public class OrganizationLevel extends BaseEntity {
    private Organization organization;
    private String name;
    private Integer levelIndex;
    private String description;
}
```

### Team (Takım)

Organizasyon içindeki takımları temsil eder.

| Alan | Tip | Açıklama |
|------|-----|----------|
| `id` | UUID | Benzersiz kimlik |
| `organization` | Organization | Bağlı olduğu organizasyon |
| `name` | String | Takım adı |
| `slug` | String | URL-friendly isim |
| `level` | OrganizationLevel | Takımın bulunduğu seviye |
| `parentTeam` | Team | Üst takım (null ise root team) |
| `childTeams` | Set<Team> | Alt takımlar |
| `depthLevel` | Integer | Hiyerarşi derinliği |
| `isExternal` | Boolean | Dış takım mı? |
| `vendorName` | String | Vendor adı (external takımlar için) |

```java
@Entity
@Table(name = "teams")
public class Team extends BaseEntity {
    private Organization organization;
    private String name;
    private String slug;
    private OrganizationLevel level;
    private Team parentTeam;
    private Set<Team> childTeams;
    private Integer depthLevel;
    private Boolean isExternal;
    private String vendorName;
}
```

### TeamAncestor (Closure Table)

Takım hiyerarşisini verimli sorgulamak için **Closure Table** pattern'i kullanılır.

| Alan | Tip | Açıklama |
|------|-----|----------|
| `id` | UUID | Benzersiz kimlik |
| `team` | Team | Takım |
| `ancestor` | Team | Ata takım |
| `depth` | Integer | Mesafe (0 = kendisi) |

```java
@Entity
@Table(name = "team_ancestors")
public class TeamAncestor {
    private UUID id;
    private Team team;
    private Team ancestor;
    private Integer depth;
    private Instant createdAt;
}
```

### TeamMembership (Takım Üyeliği)

Kullanıcı-takım ilişkisini temsil eder.

| Alan | Tip | Açıklama |
|------|-----|----------|
| `id` | UUID | Benzersiz kimlik |
| `team` | Team | Takım |
| `user` | User | Kullanıcı |
| `role` | TeamRole | Takım rolü (LEAD, MEMBER) |
| `isPrimary` | Boolean | Birincil takım mı? |

```java
@Entity
@Table(name = "team_memberships",
       uniqueConstraints = @UniqueConstraint(columnNames = {"team_id", "user_id"}))
public class TeamMembership extends BaseEntity {
    private Team team;
    private User user;
    private TeamRole role;
    private Boolean isPrimary;
}
```

---

## Enum'lar

### Role (Sistem Rolü)

```java
public enum Role {
    ADMIN,    // Sistem yöneticisi
    LEAD,     // Takım lideri
    MEMBER    // Normal üye
}
```

### TeamRole (Takım Rolü)

```java
public enum TeamRole {
    LEAD,     // Takım lideri
    MEMBER    // Takım üyesi
}
```

### EmploymentType (Çalışma Tipi)

```java
public enum EmploymentType {
    FULL_TIME,    // Tam zamanlı
    CONTRACTOR,   // Sözleşmeli
    OUTSOURCED,   // Outsource
    BOT           // Bot hesap
}
```

### UserStatus (Kullanıcı Durumu)

```java
public enum UserStatus {
    ACTIVE,    // Aktif
    INACTIVE   // Pasif
}
```

---

## REST API Endpoints

### Organization API

| Method | Endpoint | Açıklama |
|--------|----------|----------|
| `POST` | `/api/v1/organizations` | Yeni organizasyon oluştur |
| `GET` | `/api/v1/organizations` | Tüm organizasyonları listele |
| `GET` | `/api/v1/organizations/{id}` | Organizasyon detayı |
| `DELETE` | `/api/v1/organizations/{id}` | Organizasyon sil |
| `POST` | `/api/v1/organizations/{id}/levels` | Yeni seviye ekle |
| `PUT` | `/api/v1/organizations/{id}/levels/{levelIndex}` | Seviye güncelle |
| `DELETE` | `/api/v1/organizations/{id}/levels/{levelIndex}` | Seviye sil |

**Create Organization Request:**
```json
{
  "name": "Acme Corp",
  "levelNames": ["Department", "Squad", "Team"]
}
```

### Team API

| Method | Endpoint | Açıklama |
|--------|----------|----------|
| `POST` | `/api/v1/teams` | Yeni takım oluştur |
| `GET` | `/api/v1/teams/{id}` | Takım detayı |
| `GET` | `/api/v1/teams/organization/{orgId}` | Organizasyondaki takımlar |
| `GET` | `/api/v1/teams/organization/{orgId}/roots` | Root takımlar |
| `GET` | `/api/v1/teams/{parentId}/children` | Alt takımlar |
| `PUT` | `/api/v1/teams/{id}` | Takım güncelle |
| `DELETE` | `/api/v1/teams/{id}` | Takım sil |

**Create Team Request:**
```json
{
  "organizationId": "uuid",
  "levelId": "uuid",
  "parentTeamId": "uuid|null",
  "name": "Backend Team",
  "slug": "backend-team",
  "isExternal": false,
  "vendorName": null
}
```

### Team Membership API

| Method | Endpoint | Açıklama |
|--------|----------|----------|
| `POST` | `/api/v1/teams/{teamId}/members` | Takıma üye ekle |
| `GET` | `/api/v1/teams/{teamId}/members` | Takım üyelerini listele |
| `GET` | `/api/v1/teams/{teamId}/leads` | Takım liderlerini listele |
| `GET` | `/api/v1/users/{userId}/teams` | Kullanıcının takımları |
| `GET` | `/api/v1/users/{userId}/accessible-teams` | Erişilebilir takımlar (LEAD ise descendants dahil) |
| `PUT` | `/api/v1/teams/{teamId}/members/{userId}/role` | Üye rolü güncelle |
| `PUT` | `/api/v1/teams/{teamId}/members/{userId}/primary` | Birincil takım işaretle |
| `DELETE` | `/api/v1/teams/{teamId}/members/{userId}` | Takımdan çıkar |

**Add Member Request:**
```json
{
  "userId": "uuid",
  "role": "MEMBER",
  "isPrimary": false
}
```

### User API

| Method | Endpoint | Açıklama |
|--------|----------|----------|
| `POST` | `/api/v1/users` | Yeni kullanıcı oluştur |
| `GET` | `/api/v1/users` | Tüm kullanıcıları listele |
| `GET` | `/api/v1/users/{id}` | Kullanıcı detayı (ID ile) |
| `GET` | `/api/v1/users/email/{email}` | Kullanıcı detayı (email ile) |
| `GET` | `/api/v1/users/identity/{identity}` | Kullanıcı detayı (identity ile) |
| `PUT` | `/api/v1/users/{id}` | Kullanıcı güncelle |
| `DELETE` | `/api/v1/users/{id}` | Kullanıcı sil |

**Create User Request:**
```json
{
  "email": "john.doe@company.com",
  "fullName": "John Doe",
  "avatarUrl": "https://...",
  "role": "MEMBER",
  "employmentType": "FULL_TIME",
  "vendorName": null,
  "identities": ["johndoe", "john.doe@github"]
}
```

---

## Veritabanı Şeması

```sql
-- Users table
CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    avatar_url VARCHAR(500),
    role VARCHAR(50) NOT NULL DEFAULT 'MEMBER',
    employment_type VARCHAR(50) NOT NULL DEFAULT 'FULL_TIME',
    vendor_name VARCHAR(255),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT
);

-- User identities table (identity must be globally unique)
CREATE TABLE user_identities (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    identity VARCHAR(255) NOT NULL,
    PRIMARY KEY (user_id, identity),
    UNIQUE (identity)
);

-- Organizations table
CREATE TABLE organizations (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT
);

-- Organization levels table
CREATE TABLE organization_levels (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    level_index INTEGER NOT NULL,
    description VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(org_id, level_index)
);

-- Teams table
CREATE TABLE teams (
    id UUID PRIMARY KEY,
    org_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(255),
    level_id UUID NOT NULL REFERENCES organization_levels(id),
    parent_team_id UUID REFERENCES teams(id) ON DELETE SET NULL,
    depth_level INTEGER DEFAULT 0,
    is_external BOOLEAN DEFAULT FALSE,
    vendor_name VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT
);

-- Team ancestors closure table
CREATE TABLE team_ancestors (
    id UUID PRIMARY KEY,
    team_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    ancestor_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    depth INTEGER NOT NULL,
    created_at TIMESTAMP,
    UNIQUE(team_id, ancestor_id)
);

-- Team memberships table
CREATE TABLE team_memberships (
    id UUID PRIMARY KEY,
    team_id UUID NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role VARCHAR(50) NOT NULL DEFAULT 'MEMBER',
    is_primary BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT,
    UNIQUE(team_id, user_id)
);

-- Indexes
CREATE INDEX idx_user_identities_identity ON user_identities(identity);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);
CREATE INDEX idx_organization_levels_org ON organization_levels(org_id);
CREATE INDEX idx_teams_org ON teams(org_id);
CREATE INDEX idx_teams_parent ON teams(parent_team_id);
CREATE INDEX idx_teams_level ON teams(level_id);
CREATE INDEX idx_team_ancestors_team ON team_ancestors(team_id);
CREATE INDEX idx_team_ancestors_ancestor ON team_ancestors(ancestor_id);
CREATE INDEX idx_memberships_team ON team_memberships(team_id);
CREATE INDEX idx_memberships_user ON team_memberships(user_id);
```

---

## Önemli İş Mantığı

### 1. Closure Table Pattern (Team Hiyerarşisi)

Takım hiyerarşisini verimli sorgulamak için **Closure Table** pattern kullanılır:

- Her takım oluşturulduğunda:
  - Kendisi için `depth=0` kaydı eklenir
  - Parent'ın tüm ancestor'ları için `depth=1` kayıtları eklenir

**Avantajları:**
- Tüm descendant'ları tek sorguda getirme: `findDescendantTeamIds(teamId)`
- Tüm ancestor'ları tek sorguda getirme: `findAncestorTeamIds(teamId)`
- Derinlik hesabı: `depthLevel` field

### 2. User Identity Yönetimi

Bir kullanıcının birden fazla identity'si olabilir:

- GitHub username
- Git email
- Slack ID
- vb.

**Önemli:** Identity'ler global olarak unique olmalıdır. Başka bir kullanıcı tarafından kullanılamaz.

### 3. Accessible Teams (Erişilebilir Takımlar)

`getAccessibleTeamIds(userId)` metodu:

1. Kullanıcının LEAD olduğu takımları bulur
2. Bu takımların tüm descendant'larını ekler (closure table ile)
3. Kullanıcının üye olduğu tüm takımları ekler

Bu sayede bir LEAD, alt takımlara da erişim sahibi olur.

### 4. Silme Kısıtlamaları

- **Organization silinemez** → Eğer bağlı team varsa
- **Organization Level silinemez** → Eğer o level'da team varsa
- **Team silinemez** → Eğer child team varsa

---

## Exception Handling

| Exception | HTTP Status | Açıklama |
|-----------|-------------|----------|
| `OrganizationNotFoundException` | 404 | Organizasyon bulunamadı |
| `TeamNotFoundException` | 404 | Takım bulunamadı |
| `UserNotFoundException` | 404 | Kullanıcı bulunamadı |
| `UserAlreadyExistsException` | 409 | Email zaten kullanımda |
| `IdentityAlreadyExistsException` | 409 | Identity zaten kullanımda |
| `OrganizationDeletionException` | 409 | Organizasyon silinemiyor (team var) |
| `OrganizationLevelDeletionException` | 409 | Level silinemiyor (team var) |
| `TeamDeletionException` | 409 | Team silinemiyor (child var) |

---

## Kullanım Örneği

### 1. Organizasyon Oluşturma

```bash
POST /api/v1/organizations
{
  "name": "TechCorp",
  "levelNames": ["Department", "Squad", "Team"]
}
```

Response:
```json
{
  "id": "org-uuid",
  "name": "TechCorp",
  "levels": [
    {"id": "level-1-uuid", "name": "Department", "levelIndex": 0},
    {"id": "level-2-uuid", "name": "Squad", "levelIndex": 1},
    {"id": "level-3-uuid", "name": "Team", "levelIndex": 2}
  ]
}
```

### 2. Takım Hiyerarşisi Oluşturma

```bash
# Root team (Department level)
POST /api/v1/teams
{
  "organizationId": "org-uuid",
  "levelId": "level-1-uuid",
  "parentTeamId": null,
  "name": "Engineering"
}

# Squad level team
POST /api/v1/teams
{
  "organizationId": "org-uuid",
  "levelId": "level-2-uuid",
  "parentTeamId": "engineering-team-uuid",
  "name": "Platform Squad"
}

# Team level
POST /api/v1/teams
{
  "organizationId": "org-uuid",
  "levelId": "level-3-uuid",
  "parentTeamId": "platform-squad-uuid",
  "name": "Backend Team"
}
```

### 3. Kullanıcı Oluşturma ve Takıma Ekleme

```bash
# Create user
POST /api/v1/users
{
  "email": "jane@techcorp.com",
  "fullName": "Jane Smith",
  "identities": ["janesmith", "jane@github"]
}

# Add to team as LEAD
POST /api/v1/teams/backend-team-uuid/members
{
  "userId": "jane-uuid",
  "role": "LEAD",
  "isPrimary": true
}
```
