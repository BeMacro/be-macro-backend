# BE-MACRO Development Analysis - Fonksiyonel Gereksinim Spesifikasyonu

**Doküman Versiyonu:** 1.1  
**Tarih:** 23 Ocak 2026  
**Hazırlayan:** Kıdemli Teknik İş Analisti  
**Durum:** TASLAK - Paydaş Onayı Bekliyor

---

## 1. YÖNETİCİ ÖZETİ & DEĞER ÖNERİSİ

### 1.1 Teknik Özet

**BE-MACRO Development Analysis**, yazılım geliştirme ekiplerinin kod katkılarını, commit kalıplarını ve pull request dinamiklerini analiz eden bir **geliştirici metrik platformudur**. Sistem, Git repository'lerinden (GitHub, GitLab, Bitbucket, Azure DevOps) ham veri çekerek, bu verileri **satır bazlı blame analizi** ile zenginleştirir ve çalışma türlerini (New Work, Refactor, Churn, Help Others) sınıflandırır.

### 1.2 Temel Değer Önerileri

| Değer Alanı | Açıklama |
|-------------|----------|
| **Ham Veri Koruma** | Commit ve blame verileri ham olarak saklanır. Metrikler hesaplama anında türetilir - bu sayede konfigürasyon değişikliklerinde yeniden fetch gerekmez |
| **Satır Bazlı Analiz** | Geleneksel "lines added/deleted" yerine, her satırın kim tarafından, ne zaman yazıldığını bilen blame-aware analiz |
| **Çok Kaynaklı Entegrasyon** | JGit üzerinden commit/blame, Platform API üzerinden PR/Review/Comment - hibrit yaklaşım |
| **Esnek Granülarite** | Tek repo'dan organizasyon geneline kadar ölçeklenebilir analiz kapsamı |

### 1.3 BE-MACRO'nun Farkı (Metric Collector vs Development Analysis)

> **KRİTİK AYRIM**: BE-MACRO, Agile Space Metric Collector'dan farklı bir ürün değil, **tamamlayıcı bir modüldür**.

| Metric Collector | Development Analysis |
|------------------|----------------------|
| Jira/Azure DevOps'tan **Work Item** çeker | Git platformlarından **Commit/PR** çeker |
| Board/Sprint bazlı analiz | Repository/Branch bazlı analiz |
| Cycle Time, Lead Time, Ping-Pong | New Work, Churn, Code Ownership |
| İş takip metrikleri | Kod geliştirme metrikleri |

---

## 2. KAPSAM & SINIRLAR (Scope & Limitations)

### 2.1 MVP Kapsamı (v1.0)

| Alan | Kapsam İçi ✅ | Kapsam Dışı ❌ |
|------|--------------|----------------|
| **Platformlar** | GitHub, GitLab | Bitbucket, Azure DevOps (v2.0) |
| **Veri Kaynakları** | Commit, PR, Review | Issue, Wiki, Pipeline |
| **Analiz Tipi** | Development Analysis | Cross-repo correlation |
| **Selection Mode** | Single Repo, All Accessible, Filter by Org | Multi-datasource aggregation |
| **Blame Derinliği** | Son commit'in parent'ına kadar | Full history blame graph |
| **Branch Stratejisi** | Default branch | Multi-branch comparison |

### 2.2 Teknik Sınırlamalar

1. **JGit Kısıtlamaları**
   - PR Review, Comment bilgileri JGit üzerinden alınamaz → Platform API kullanılmalı
   - Shallow clone desteği sınırlı → Initial sync süresi uzun olabilir

2. **Platform API Rate Limits**
   - GitHub: 5000 req/hour (authenticated)
   - GitLab: 2000 req/min (tier'a göre değişir)
   - **Mitigasyon**: Backoff + retry + queue mekanizması

3. **Blame Hesaplama Maliyeti**
   - Büyük dosyalarda (>10K satır) blame pahalı
   - **Mitigasyon**: `maxLinesPerFile`, `excludedExtensions` filtreleri

---

## 3. ANALYSIS WIZARD - ADIM ADIM KONFİGÜRASYON AKIŞI

Development Analysis oluşturma, kullanıcıyı adım adım yönlendiren bir **Wizard** yaklaşımı ile gerçekleştirilir. Her adım belirli bir konfigürasyon alanına odaklanır.

### 3.1 Wizard Adımları Özeti

```
┌─────────────────────────────────────────────────────────────────────────┐
│                    DEVELOPMENT ANALYSIS WIZARD                          │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  STEP 1        STEP 2        STEP 3        STEP 4        STEP 5        │
│  ──────        ──────        ──────        ──────        ──────        │
│  SOURCE &      METRIC        EXCLUSION     SCHEDULE &    PR            │
│  REPOSITORY    SETTINGS      RULES         TIMEFRAME     SETTINGS      │
│                                                                         │
│  ▼              ▼              ▼              ▼              ▼         │
│  ┌──────┐     ┌──────┐     ┌──────┐     ┌──────┐     ┌──────┐        │
│  │ Data │     │Churn │     │ File │     │ Sync │     │  PR  │        │
│  │Source│ →   │Thresh│ →   │Exclude│ →   │ Time │ →   │ Size │        │
│  │ Repo │     │Multi │     │ Path │     │Sched │     │Target│        │
│  │Select│     │pliers│     │ Size │     │ Retry│     │Filter│        │
│  └──────┘     └──────┘     └──────┘     └──────┘     └──────┘        │
│                                                                         │
│                              ▼                                          │
│                        ┌──────────┐                                     │
│                        │  STEP 6  │                                     │
│                        │  REVIEW  │                                     │
│                        │ & CREATE │                                     │
│                        └──────────┘                                     │
└─────────────────────────────────────────────────────────────────────────┘
```

---

### 3.2 STEP 1: Source & Repository Selection

Bu adım, hangi veri kaynağından hangi repository'lerin analiz edileceğini belirler.

#### 3.2.1 Alt Akış: Datasource Seçimi

| Element | Açıklama |
|---------|----------|
| **Datasource Listesi** | Kullanıcının oluşturduğu bağlı datasource'lar (GitHub Token, GitLab PAT vb.) |
| **Durum Göstergesi** | CONNECTED / DISCONNECTED badge |
| **Platform İkonu** | GitHub, GitLab, Bitbucket, Azure DevOps |

#### 3.2.2 Alt Akış: Selection Mode

Datasource seçildikten sonra, **iki ana mod** sunulur:

```
┌────────────────────────────────────────────────────────────────┐
│              REPOSITORY SELECTION MODE                         │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│   ┌─────────────────────┐    ┌─────────────────────┐          │
│   │   ALL ACCESSIBLE    │    │     FILTER BY       │          │
│   │                     │    │                     │          │
│   │ Token'ın eriştiği   │    │ Belirli org/repo    │          │
│   │ TÜM repository'ler  │    │ seçerek filtrele    │          │
│   └─────────────────────┘    └─────────────────────┘          │
│                                                                │
│   * GitHub/GitLab only        Tüm platformlar                 │
│                                                                │
└────────────────────────────────────────────────────────────────┘
```

#### 3.2.3 Alt Akış: Filter By Seçenekleri

"Filter By" seçildiğinde, üç alt seçenek sunulur:

| Filter Mode | Açıklama | Gösterilen UI Elementleri |
|-------------|----------|---------------------------|
| **Paste URL** | Doğrudan repo URL'i yapıştır | URL input + Verify butonu |
| **Organization (All Repos)** | Org seç, tüm repo'ları al | Org dropdown + Info card |
| **Organization + Repository** | Org seç, sonra repo seç | Org dropdown + Repo search/list |

#### 3.2.4 Alt Akış: Analysis Mode (Çoklu Repo Durumunda)

**All Accessible** veya **Organization (All Repos)** seçildiğinde, ek bir seçim sunulur:

```
┌────────────────────────────────────────────────────────────────┐
│                    ANALYSIS MODE                               │
│  (Sadece çoklu repo seçimlerinde gösterilir)                   │
├────────────────────────────────────────────────────────────────┤
│                                                                │
│   ┌─────────────────────────┐    ┌─────────────────────────┐  │
│   │    COMBINED ANALYSIS    │    │   SEPARATE ANALYSES     │  │
│   │         ○               │    │         ○               │  │
│   │                         │    │                         │  │
│   │ Tüm repository'ler      │    │ Her repository ayrı     │  │
│   │ TEK bir analiz kartı    │    │ bir analiz kartı olur   │  │
│   │ olarak birleştirilir.   │    │                         │  │
│   │                         │    │ Dallanma seçimi:        │  │
│   │ Best for: Org-wide      │    │ ┌───────────────────┐   │  │
│   │ metrics                 │    │ │ ○ By Organizations│   │  │
│   │                         │    │ │ ○ By Repositories │   │  │
│   │                         │    │ └───────────────────┘   │  │
│   └─────────────────────────┘    └─────────────────────────┘  │
│                                                                │
└────────────────────────────────────────────────────────────────┘
```

---

### 3.3 SEPARATE ANALYSIS DALLAMA MANTIĞI

> **KRİTİK KARAR**: Separate Analysis seçildiğinde, analiz nasıl dallanır?

#### 3.3.1 Dallanma Seçenekleri

| Dallanma Tipi | Açıklama | Oluşan Analiz Sayısı |
|---------------|----------|----------------------|
| **By Organizations** | Her organizasyon bir analiz kartı | Erişilen org sayısı kadar |
| **By Repositories** | Her repository bir analiz kartı | Erişilen repo sayısı kadar |

#### 3.3.2 Senaryo Matrisi

Token'ın erişebildiği yapı:
```
├── acme-corp (Organization)
│   ├── backend-api
│   ├── frontend-app
│   └── mobile-app
├── beta-inc (Organization)
│   ├── data-pipeline
│   └── ml-service
└── personal (User Account)
    └── side-project
```
**Toplam: 3 organizasyon, 6 repository**

| Selection Mode | Analysis Mode | Dallanma | Sonuç |
|----------------|---------------|----------|-------|
| All Accessible | Combined | - | **1 analiz** (tüm 6 repo birleşik) |
| All Accessible | Separate | By Organizations | **3 analiz** (acme-corp, beta-inc, personal) |
| All Accessible | Separate | By Repositories | **6 analiz** (her repo ayrı) |
| Filter By Org (acme-corp) | Combined | - | **1 analiz** (acme-corp'un 3 repo'su birleşik) |
| Filter By Org (acme-corp) | Separate | - | **3 analiz** (backend-api, frontend-app, mobile-app) |
| Filter By Org + Repo | - | - | **1 analiz** (seçilen tek repo) |
| Paste URL | - | - | **1 analiz** (URL'deki repo) |

#### 3.3.3 Gherkin Senaryoları

```gherkin
Feature: Separate Analysis Dallanma Mantığı

  Background:
    Given Kullanıcının GitHub token'ı şu yapıya erişebiliyor:
      | organization | repositories                          |
      | acme-corp    | backend-api, frontend-app, mobile-app |
      | beta-inc     | data-pipeline, ml-service             |
      | personal     | side-project                          |

  # ============ ALL ACCESSIBLE SENARYOLARI ============

  Scenario: All Accessible + Separate + By Organizations
    Given Kullanıcı "All Accessible" selection mode seçmiş
    And Kullanıcı "Separate Analyses" analysis mode seçmiş
    When Kullanıcı dallanma olarak "By Organizations" seçer
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem 3 adet DevelopmentAnalysis entity'si oluşturur:
      | name                              | selectionMode   | organization | repositoryFullName |
      | acme-corp - All Repositories      | FILTER_BY_ORG   | acme-corp    | *                  |
      | beta-inc - All Repositories       | FILTER_BY_ORG   | beta-inc     | *                  |
      | personal - All Repositories       | FILTER_BY_ORG   | personal     | *                  |
    And Dashboard'da 3 ayrı analiz kartı görünür
    And Her kart kendi organizasyonunun repo'larını analiz eder

  Scenario: All Accessible + Separate + By Repositories
    Given Kullanıcı "All Accessible" selection mode seçmiş
    And Kullanıcı "Separate Analyses" analysis mode seçmiş
    When Kullanıcı dallanma olarak "By Repositories" seçer
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem 6 adet DevelopmentAnalysis entity'si oluşturur:
      | name                      | selectionMode | repositoryFullName        |
      | acme-corp/backend-api     | SINGLE_REPO   | acme-corp/backend-api     |
      | acme-corp/frontend-app    | SINGLE_REPO   | acme-corp/frontend-app    |
      | acme-corp/mobile-app      | SINGLE_REPO   | acme-corp/mobile-app      |
      | beta-inc/data-pipeline    | SINGLE_REPO   | beta-inc/data-pipeline    |
      | beta-inc/ml-service       | SINGLE_REPO   | beta-inc/ml-service       |
      | personal/side-project     | SINGLE_REPO   | personal/side-project     |
    And Dashboard'da 6 ayrı analiz kartı görünür

  # ============ FILTER BY ORG SENARYOLARI ============

  Scenario: Filter By Org + Separate (Otomatik Repo Dallanma)
    Given Kullanıcı "Filter By" → "Organization (All Repos)" seçmiş
    And Kullanıcı organizasyon olarak "acme-corp" seçmiş
    And "acme-corp" altında 3 repository bulunuyor
    When Kullanıcı "Separate Analyses" seçer
    # NOT: Bu durumda dallanma seçimi gösterilmez, 
    # çünkü org zaten seçilmiş - otomatik repo bazlı dallanır
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem 3 adet DevelopmentAnalysis entity'si oluşturur:
      | name                      | selectionMode | organization | repositoryFullName     |
      | acme-corp/backend-api     | SINGLE_REPO   | acme-corp    | acme-corp/backend-api  |
      | acme-corp/frontend-app    | SINGLE_REPO   | acme-corp    | acme-corp/frontend-app |
      | acme-corp/mobile-app      | SINGLE_REPO   | acme-corp    | acme-corp/mobile-app   |

  # ============ EDGE CASES ============

  Scenario: Separate seçildi ama tek org/repo varsa
    Given Token sadece 1 organizasyona erişebiliyor (personal)
    And Personal altında sadece 1 repository var (side-project)
    When Kullanıcı "All Accessible" + "Separate" + "By Organizations" seçer
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem 1 adet DevelopmentAnalysis entity'si oluşturur
    And Sistem info mesajı gösterir: "Only 1 organization found, creating single analysis"
```

#### 3.3.4 UI State Machine

```
┌─────────────────────────────────────────────────────────────────────────┐
│                     SELECTION STATE MACHINE                             │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│  [Datasource Selected]                                                  │
│         │                                                               │
│         ▼                                                               │
│  ┌─────────────────┐                                                    │
│  │ Platform Check  │                                                    │
│  └────────┬────────┘                                                    │
│           │                                                             │
│     ┌─────┴─────┐                                                       │
│     ▼           ▼                                                       │
│ [GitHub/GitLab] [Bitbucket/Azure]                                       │
│     │                │                                                  │
│     │                └──► Filter By Only (All Accessible disabled)      │
│     ▼                                                                   │
│  ┌──────────────────────────────────────┐                              │
│  │     Show: All Accessible | Filter By │                              │
│  └────────────────┬─────────────────────┘                              │
│                   │                                                     │
│     ┌─────────────┴─────────────┐                                       │
│     ▼                           ▼                                       │
│ [All Accessible]          [Filter By]                                   │
│     │                           │                                       │
│     │                     ┌─────┴─────────────┐                         │
│     │                     ▼         ▼         ▼                         │
│     │                  [URL]   [Org All]  [Org+Repo]                    │
│     │                     │         │         │                         │
│     │                     │         │         └──► Single Repo          │
│     │                     │         │              (No Analysis Mode)   │
│     │                     │         │                                   │
│     │                     │         └──► Show Analysis Mode             │
│     │                     │              (Combined/Separate)            │
│     │                     │              If Separate: Repo-level only   │
│     │                     │                                             │
│     │                     └──► Single Repo (Verified)                   │
│     │                          (No Analysis Mode)                       │
│     │                                                                   │
│     └──► Show Analysis Mode (Combined/Separate)                         │
│          If Separate: Show Branching (By Org / By Repo)                 │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

---

### 3.4 STEP 2: Metric Settings

Çalışma türlerinin nasıl sınıflandırılacağını ve ağırlıklandırılacağını belirler.

| Ayar | Varsayılan | Açıklama |
|------|------------|----------|
| **Churn Threshold (days)** | 21 | Bu süre içinde aynı satırı aynı kişi değiştirirse = Churn |
| **New Work Multiplier** | 1.0 | Yeni satırlar için çarpan |
| **Refactor Multiplier** | 0.8 | Eski kodu düzenleme çarpanı |
| **Churn Multiplier** | 0.7 | Kendi kodunu tekrar değiştirme çarpanı |
| **Help Others Multiplier** | 1.1 | Başkasının kodunu iyileştirme çarpanı |
| **Addition Multiplier** | 1.0 | Satır ekleme çarpanı |
| **Deletion Multiplier** | 0.5 | Satır silme çarpanı |

---

### 3.5 STEP 3: Exclusion Rules

Analiz dışında tutulacak dosya ve commit'leri belirler.

| Kategori | Ayar | Varsayılan |
|----------|------|------------|
| **File Extensions** | Excluded Extensions | `.min.js, .lock, .svg, .png...` |
| **Paths** | Excluded Paths | `node_modules/, vendor/, dist/...` |
| **Size Limits** | Max File Size (KB) | 1024 |
| **Size Limits** | Max Lines per File | 10000 |
| **Commits** | Exclude Merge Commits | ✅ true |
| **Commits** | Exclude Bot Commits | ✅ true |
| **Commits** | Bot Patterns | `dependabot, renovate, github-actions...` |

---

### 3.6 STEP 4: Schedule & Timeframe

Senkronizasyon zamanlamasını ve analiz zaman aralığını belirler.

| Kategori | Ayar | Varsayılan | Açıklama |
|----------|------|------------|----------|
| **Timeframe** | Initial Sync Days | 730 (2 yıl) | Geçmişe ne kadar gidilecek |
| **Timeframe** | Analysis Start Date | - | Alternatif: Belirli tarihten başla |
| **Scheduler** | Scheduler Enabled | ✅ true | Otomatik sync aktif mi |
| **Scheduler** | Fetch Interval (min) | 15 | Ne sıklıkla yeni commit çekilsin |
| **Scheduler** | Reanalysis Interval (hours) | 24 | Mevcut veriler ne sıklıkla yeniden analiz edilsin |
| **Health** | Inactive Threshold (days) | 30 | Bu süre commit yoksa repo "inactive" |
| **Retry** | Max Retries | 3 | Hata durumunda kaç kez denenecek |

**UI: Quick Select Buttons**
```
┌────────────────────────────────────────────┐
│  How far back should we analyze?           │
│                                            │
│  [6 months]  [1 year]  [2 years]  [All]   │
│                  ↑                         │
│             Selected                       │
└────────────────────────────────────────────┘
```

---

### 3.7 STEP 5: PR Settings

Pull Request analiz parametrelerini belirler.

| Kategori | Ayar | Varsayılan | Açıklama |
|----------|------|------------|----------|
| **Size Categories** | Small PR Lines | < 50 | Bu satırdan az = Small |
| **Size Categories** | Medium PR Max Lines | ≤ 200 | Bu satıra kadar = Medium |
| **Size Categories** | Large PR Lines | > 400 | Bu satırdan fazla = Large |
| **Targets** | First Review Target (hours) | 4 | İlk review için hedef süre |
| **Targets** | Merge Time Target (hours) | 24 | Merge için hedef süre |
| **Filters** | Include Draft PRs | ❌ false | Draft PR'ları dahil et |
| **Filters** | Include Closed PRs | ✅ true | Merge edilmeden kapatılanları dahil et |

---

### 3.8 STEP 6: Review & Create

Tüm konfigürasyonun özet görünümü ve onay adımı.

| Section | Gösterilen Bilgi |
|---------|------------------|
| **Source** | Datasource, Platform, Selection Mode, Target Repos |
| **Metrics** | Churn Threshold, Multipliers özeti |
| **Exclusions** | Extension count, Merge/Bot exclusion status |
| **Schedule** | Enabled/Disabled, Timeframe, Interval |
| **PR Settings** | Size thresholds, Target hours |

**Aksiyonlar:**
- ← Back: Önceki adıma dön
- Create Analysis: Analizi oluştur ve sync'i başlat

---

## 4. DETAYLI USER STORIES (Kullanıcı Hikayeleri)

### 4.1 Epic: Development Analysis Oluşturma

---

#### US-DA-001: Tek Repository için Development Analysis Oluşturma

**Başlık:** Bir Mühendislik Yöneticisi olarak, tek bir repository için development analysis oluşturmak istiyorum, böylece o repo'daki geliştirici performansını ve kod kalitesini izleyebilirim.

**Story Points:** 5  
**Priority:** P0 - Critical

**Kabul Kriterleri (Gherkin Syntax):**

```gherkin
Feature: Tek Repository Development Analysis Oluşturma

  Background:
    Given Kullanıcı geçerli bir datasource (GitHub/GitLab) oluşturmuş
    And Datasource "CONNECTED" durumunda

  Scenario: Başarılı analiz oluşturma - Organization + Repository seçimi
    Given Kullanıcı "Create Development Analysis" wizard'ını açmış
    And Kullanıcı datasource olarak "My GitHub Token" seçmiş
    When Kullanıcı "Filter By" → "Organization + Repository" seçer
    And Kullanıcı organizasyon listesinden "acme-corp" seçer
    And Kullanıcı repository listesinden "backend-api" seçer
    And Kullanıcı default branch olarak "main" belirler
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem "DevelopmentAnalysis" entity'si oluşturur
    And Entity şu değerlere sahip olmalı:
      | field               | value                    |
      | selectionMode       | SINGLE_REPO              |
      | organization        | acme-corp                |
      | repositoryFullName  | acme-corp/backend-api    |
      | status              | PENDING                  |
    And Sistem async olarak ilk sync'i başlatır

  Scenario: Başarılı analiz oluşturma - URL ile doğrudan erişim
    Given Kullanıcı "Create Development Analysis" wizard'ını açmış
    When Kullanıcı "Filter By" → "Paste URL" seçer
    And Kullanıcı URL olarak "https://github.com/acme-corp/backend-api" girer
    And Kullanıcı "Verify" butonuna tıklar
    Then Sistem repository erişimini doğrular
    And Doğrulama sonucu şu bilgileri içerir:
      | field           | value              |
      | accessible      | true               |
      | organization    | acme-corp          |
      | repositoryName  | backend-api        |
      | defaultBranch   | main               |
      | visibility      | private            |
    When Kullanıcı "Create Analysis" butonuna tıklar
    Then Analiz başarıyla oluşturulur

  Scenario: Hata durumu - Erişim yetkisi olmayan repository
    Given Kullanıcı "Filter By" → "Paste URL" seçmiş
    When Kullanıcı URL olarak "https://github.com/secret-org/private-repo" girer
    And Kullanıcı "Verify" butonuna tıklar
    Then Sistem 403/404 hatası alır
    And Kullanıcıya "Repository not accessible. Please check URL or token permissions." mesajı gösterilir
    And "Create Analysis" butonu disabled kalır

  Scenario: Hata durumu - Geçersiz URL formatı
    When Kullanıcı URL olarak "not-a-valid-url" girer
    And Kullanıcı "Verify" butonuna tıklar
    Then Sistem "Invalid repository URL format" hatası gösterir
    And Backend'e API çağrısı yapılmaz
```

---

#### US-DA-002: Organizasyon Genelinde Development Analysis Oluşturma (All Repos)

**Başlık:** Bir Platform Mühendisi olarak, bir organizasyondaki tüm repository'ler için toplu analysis oluşturmak istiyorum, böylece organizasyon genelindeki geliştirme trendlerini görebilirim.

**Story Points:** 8  
**Priority:** P0 - Critical

**Kabul Kriterleri (Gherkin Syntax):**

```gherkin
Feature: Organizasyon Bazlı Toplu Analysis Oluşturma

  Scenario: Combined Analysis - Tek kart, tüm repo'lar
    Given Kullanıcı "Filter By" → "Organization (All Repos)" seçmiş
    And Kullanıcı organizasyon olarak "acme-corp" seçmiş
    And "acme-corp" altında 15 repository bulunuyor
    When Kullanıcı "Analysis Mode" olarak "Combined Analysis" seçer
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem TEK bir DevelopmentAnalysis entity'si oluşturur:
      | field               | value           |
      | selectionMode       | FILTER_BY_ORG   |
      | organization        | acme-corp       |
      | repositoryFullName  | *               |
      | name                | acme-corp - All Repositories |
    And Dashboard'da TEK bir analiz kartı görünür
    And Kart içinde 15 repo'nun aggregated metrikleri gösterilir

  Scenario: Separate Analysis - Her repo için ayrı kart
    Given Kullanıcı "Filter By" → "Organization (All Repos)" seçmiş
    And Kullanıcı organizasyon olarak "acme-corp" seçmiş
    And "acme-corp" altında 15 repository bulunuyor
    When Kullanıcı "Analysis Mode" olarak "Separate Analyses" seçer
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem 15 adet DevelopmentAnalysis entity'si oluşturur
    And Her entity şu yapıya sahip olmalı:
      | field               | value                        |
      | selectionMode       | SINGLE_REPO                  |
      | organization        | acme-corp                    |
      | repositoryFullName  | acme-corp/{repo_name}        |
    And Dashboard'da 15 ayrı analiz kartı görünür

  Scenario: Edge Case - Organizasyonda repository yok
    Given Kullanıcı organizasyon olarak "empty-org" seçmiş
    And "empty-org" altında 0 repository bulunuyor
    When Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem "No repositories found in this organization" uyarısı gösterir
    And Analiz oluşturulmaz
```

---

#### US-DA-003: All Accessible Repositories Analysis

**Başlık:** Bir DevOps Mühendisi olarak, token'ımın erişebildiği tüm repository'leri tek seferde analiz altına almak istiyorum, böylece tüm görünürlüğümü tek bir yerden yönetebilirim.

**Story Points:** 8  
**Priority:** P1 - High

**Kabul Kriterleri (Gherkin Syntax):**

```gherkin
Feature: All Accessible Repositories Analysis

  Background:
    Given Kullanıcının GitHub token'ı 3 farklı organizasyona erişebiliyor:
      | organization | repo_count |
      | acme-corp    | 10         |
      | beta-inc     | 5          |
      | personal     | 3          |
    # Toplam: 3 organizasyon, 18 repository

  # ============ COMBINED MODE ============

  Scenario: Combined All Accessible - Tek mega analiz
    Given Kullanıcı "All Accessible" selection mode seçmiş
    When Kullanıcı "Analysis Mode" olarak "Combined Analysis" seçer
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem TEK bir DevelopmentAnalysis entity'si oluşturur:
      | field               | value                                |
      | selectionMode       | ALL_ACCESSIBLE                       |
      | organization        | *                                    |
      | repositoryFullName  | *                                    |
      | name                | {datasource_name} - All Repositories |
    And Sistem 18 repository'yi discover eder ve sync'e başlar
    And Dashboard'da tek bir kart görünür
    And Kart tüm 18 repo'nun aggregated metriklerini gösterir

  # ============ SEPARATE MODE - DALLAMA SEÇENEKLERİ ============

  Scenario: Separate + By Organizations - Her organizasyon bir analiz
    Given Kullanıcı "All Accessible" selection mode seçmiş
    And Kullanıcı "Analysis Mode" olarak "Separate Analyses" seçmiş
    When Kullanıcı dallanma seçeneği olarak "By Organizations" seçer
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem 3 adet DevelopmentAnalysis entity'si oluşturur:
      | name                              | selectionMode   | organization | repositoryFullName |
      | acme-corp - All Repositories      | FILTER_BY_ORG   | acme-corp    | *                  |
      | beta-inc - All Repositories       | FILTER_BY_ORG   | beta-inc     | *                  |
      | personal - All Repositories       | FILTER_BY_ORG   | personal     | *                  |
    And Dashboard'da 3 ayrı analiz kartı görünür
    And "acme-corp" kartı 10 repo'nun metriklerini gösterir
    And "beta-inc" kartı 5 repo'nun metriklerini gösterir
    And "personal" kartı 3 repo'nun metriklerini gösterir

  Scenario: Separate + By Repositories - Her repository bir analiz
    Given Kullanıcı "All Accessible" selection mode seçmiş
    And Kullanıcı "Analysis Mode" olarak "Separate Analyses" seçmiş
    When Kullanıcı dallanma seçeneği olarak "By Repositories" seçer
    And Kullanıcı "Create Analysis" butonuna tıklar
    Then Sistem 18 adet DevelopmentAnalysis entity'si oluşturur
    And Her repository için ayrı bir entity:
      | name                          | selectionMode | organization | repositoryFullName       |
      | acme-corp/repo-1              | SINGLE_REPO   | acme-corp    | acme-corp/repo-1         |
      | acme-corp/repo-2              | SINGLE_REPO   | acme-corp    | acme-corp/repo-2         |
      | ...                           | ...           | ...          | ...                      |
      | beta-inc/data-pipeline        | SINGLE_REPO   | beta-inc     | beta-inc/data-pipeline   |
      | ...                           | ...           | ...          | ...                      |
      | personal/side-project         | SINGLE_REPO   | personal     | personal/side-project    |
    And Dashboard'da 18 ayrı analiz kartı görünür
    And Her kart tek bir repo'nun detaylı metriklerini gösterir

  # ============ EDGE CASES ============

  Scenario: Separate seçildi ama dallanma seçimi gösterilmeli
    Given Kullanıcı "All Accessible" selection mode seçmiş
    When Kullanıcı "Analysis Mode" olarak "Separate Analyses" seçer
    Then UI'da dallanma seçeneği görünür:
      | Seçenek           | Açıklama                              |
      | By Organizations  | Her organizasyon bir analiz kartı (3) |
      | By Repositories   | Her repository bir analiz kartı (18)  |
    And Seçenek yanında parantez içinde sayı gösterilir

  Scenario: Tek organizasyon varsa dallanma otomatik By Repositories
    Given Token sadece 1 organizasyona erişebiliyor (acme-corp, 10 repo)
    When Kullanıcı "All Accessible" + "Separate Analyses" seçer
    Then Dallanma seçeneği gösterilmez (anlamsız olur)
    And Sistem otomatik olarak By Repositories uygular
    And 10 adet DevelopmentAnalysis entity'si oluşturulur
    And Info mesajı: "Single organization detected. Creating separate analysis for each repository."

  Scenario: Platform Kısıtlaması - Bitbucket ALL_ACCESSIBLE desteklemiyor
    Given Kullanıcı Bitbucket datasource seçmiş
    When Kullanıcı "All Accessible" seçeneğini görmek ister
    Then "All Accessible" seçeneği görünmez veya disabled
    And Tooltip: "Bitbucket requires workspace selection"
```

---

### 3.2 Epic: Commit & PR Data Collection

---

#### US-DA-010: Commit Verisi Toplama ve Ham Saklama

**Başlık:** Sistem olarak, repository'deki commit'leri ham formatta saklamak istiyorum, böylece metrik hesaplamaları her zaman güncel konfigürasyona göre yapılabilir.

**Story Points:** 13  
**Priority:** P0 - Critical

**Kabul Kriterleri (Gherkin Syntax):**

```gherkin
Feature: Commit Data Collection - Raw Data First Approach

  Scenario: Başarılı commit sync - Initial sync
    Given DevelopmentAnalysis "PENDING" durumunda
    And initialSyncDays = 365 (1 yıl geriye git)
    And Repository'de son 1 yılda 500 commit var
    When Scheduler sync job'ını tetikler
    Then Sistem JGit ile repository'yi clone eder (veya fetch eder)
    And Her commit için şu RAW veriler saklanır:
      | Field             | Kaynak                | Açıklama                    |
      | sha               | JGit RevCommit        | Commit hash                 |
      | message           | JGit RevCommit        | Full commit message         |
      | authorEmail       | JGit PersonIdent      | Author email                |
      | authorName        | JGit PersonIdent      | Author name                 |
      | authorDate        | JGit PersonIdent      | When authored               |
      | committerEmail    | JGit PersonIdent      | Committer email             |
      | committerDate     | JGit PersonIdent      | When committed              |
      | parentShas        | JGit RevCommit        | Parent commit SHA'lar       |
      | isMergeCommit     | parentShas.size > 1   | Merge commit flag           |
      | rawJson           | Optional              | Platform API response (varsa)|
    And Her commit için FileChange listesi oluşturulur:
      | Field          | Kaynak          |
      | filePath       | DiffEntry       |
      | oldFilePath    | DiffEntry       |
      | changeType     | ADD/MODIFY/DELETE/RENAME |
      | changedLines   | Blame analizi   |

  Scenario: Blame Analizi - Satır bazlı önceki durum
    Given Bir commit'te "src/main/Service.java" dosyası MODIFY edilmiş
    And Bu dosyada 5 satır değişmiş
    When Blame analizi çalıştırılır
    Then Her değişen satır için ChangedLine kaydı oluşturulur:
      | Field         | Açıklama                                    |
      | lineNumber    | Dosyadaki satır numarası                    |
      | previousState | LineBlameState (önceki commit bilgisi)      |
      | currentState  | LineBlameState (şu anki commit bilgisi)     |
      | type          | NEW / MODIFIED / DELETED                    |
    And previousState şu bilgileri içerir:
      | content       | Satırın önceki içeriği                      |
      | authorEmail   | O satırı en son yazan kişi                  |
      | commitSha     | O satırın geldiği commit                    |
      | commitDate    | O commit'in tarihi                          |

  Scenario: Hesaplama YAPILMAZ - Sadece raw data
    Given Commit ve FileChange verileri saklandı
    Then Şu alanlar HESAPLANMAZ ve saklanmaz:
      | Alan              | Neden                                      |
      | totalAdditions    | Runtime'da hesaplanır                      |
      | totalDeletions    | Runtime'da hesaplanır                      |
      | workType          | Threshold'a bağlı, config değişebilir      |
      | churnScore        | Multiplier'a bağlı, config değişebilir     |
    And DevelopmentAnalysis status = "FINISHED"
    And totalCommits = 500 (sadece count)

  Scenario: Incremental Sync - Delta fetch
    Given DevelopmentAnalysis "FINISHED" durumunda
    And lastSyncAt = 2 saat önce
    And Son 2 saatte 3 yeni commit yapılmış
    When Scheduler next sync'i tetikler
    Then Sistem sadece yeni 3 commit'i fetch eder
    And Mevcut commit'ler güncellenmez (immutable)
    And totalCommits = 503 olur

  Scenario: Edge Case - Büyük dosya exclude
    Given Commit'te "assets/large-bundle.min.js" değişmiş (50K satır)
    And maxLinesPerFile = 10000
    When Blame analizi çalıştırılır
    Then Bu dosya için changedLines BOŞ bırakılır
    And Dosya metadata'sı (path, changeType) kaydedilir
    And Log: "Skipping blame for large file: assets/large-bundle.min.js (50000 lines > 10000 limit)"
```

---

#### US-DA-011: Pull Request Verisi Toplama

**Başlık:** Sistem olarak, PR bilgilerini (review, comment dahil) Platform API üzerinden çekmek istiyorum, çünkü JGit bu verilere erişim sağlamıyor.

**Story Points:** 8  
**Priority:** P0 - Critical

**Kabul Kriterleri (Gherkin Syntax):**

```gherkin
Feature: Pull Request Data Collection via Platform API

  Background:
    Given DevelopmentAnalysis için commit sync tamamlanmış
    And includeDraftPrs = false
    And includeClosedPrs = true

  Scenario: PR Sync - Temel PR bilgileri
    Given Repository'de 50 PR var (30 merged, 10 open, 10 closed)
    When PR sync job'ı çalışır
    Then Sistem Platform API'dan (GitHub/GitLab) PR'ları çeker
    And Her PR için şu veriler saklanır:
      | Field            | Kaynak            |
      | externalId       | API Response      |
      | number           | PR numarası       |
      | title            | PR başlığı        |
      | description      | PR açıklaması     |
      | author           | Contributor       |
      | sourceBranch     | Feature branch    |
      | targetBranch     | main/master       |
      | state            | OPEN/MERGED/CLOSED|
      | draft            | true/false        |
      | createdAt        | ISO timestamp     |
      | mergedAt         | nullable          |
      | closedAt         | nullable          |
      | mergeCommitSha   | Merge commit      |
      | commitShas       | PR'daki commit'ler|
    And Draft PR'lar atlanır (includeDraftPrs = false)
    And Sadece MERGED + CLOSED PR'lar sync edilir

  Scenario: PR Review Sync
    Given PR #42 için 3 review var
    When Review sync çalışır
    Then Her review için şu veriler saklanır:
      | Field        | Açıklama                     |
      | reviewer     | Review yapan kişi            |
      | state        | APPROVED/CHANGES_REQUESTED/COMMENTED |
      | body         | Review comment               |
      | submittedAt  | Review timestamp             |
    And PR.reviews listesine eklenir

  Scenario: PR-Commit Bağlantısı
    Given PR #42 merge edilmiş
    And PR'da 5 commit var: [sha1, sha2, sha3, sha4, sha5]
    And Bu commit'lerden 4'ü Commit tablosunda mevcut
    When PR sync tamamlanır
    Then PR.commitShas = [sha1, sha2, sha3, sha4, sha5]
    And İlişkili Commit entity'lerinden PR'a referans oluşturulabilir

  Scenario: Edge Case - API Rate Limit
    Given GitHub API rate limit'e ulaşıldı (5000/hour aşıldı)
    When PR sync çalışır
    Then Sistem 429 Too Many Requests alır
    And Retry-After header'ına göre bekler
    And PR sync durumu "RATE_LIMITED" olur
    And Kullanıcıya notification: "PR sync paused due to API rate limits. Will resume in X minutes."
```

---

### 3.3 Epic: Metric Calculation (Runtime)

---

#### US-DA-020: Work Type Classification - Runtime Calculation

**Başlık:** Dashboard kullanıcısı olarak, her satır değişikliğinin work type'ını (New Work, Churn, Refactor, Help Others) görmek istiyorum, böylece ekibin çalışma kalıplarını anlayabilirim.

**Story Points:** 8  
**Priority:** P0 - Critical

**Kabul Kriterleri (Gherkin Syntax):**

```gherkin
Feature: Runtime Work Type Classification

  Background:
    Given EffectiveAnalysisSettings şu değerlere sahip:
      | setting              | value |
      | churnThresholdDays   | 21    |
      | newWorkMultiplier    | 1.0   |
      | refactorMultiplier   | 0.8   |
      | churnMultiplier      | 0.7   |
      | helpOthersMultiplier | 1.1   |

  Scenario Outline: Work Type Belirleme Mantığı
    Given Bir ChangedLine kaydı var:
      | previousState.authorEmail | <prev_author>   |
      | previousState.commitDate  | <prev_date>     |
      | currentState.authorEmail  | <curr_author>   |
      | currentState.commitDate   | <curr_date>     |
      | type                      | <line_type>     |
    When Work type hesaplanır
    Then WorkType = "<expected_work_type>"

    Examples:
      | line_type | prev_author      | curr_author     | prev_date  | curr_date  | expected_work_type |
      | NEW       | null             | dev@company.com | null       | today      | NEW_WORK           |
      | DELETED   | dev@company.com  | null            | 30 days ago| today      | REFACTOR           |
      | MODIFIED  | dev@company.com  | dev@company.com | 10 days ago| today      | CHURN              |
      | MODIFIED  | dev@company.com  | dev@company.com | 30 days ago| today      | REFACTOR           |
      | MODIFIED  | old@company.com  | new@company.com | 10 days ago| today      | HELP_OTHERS        |
      | MODIFIED  | old@company.com  | new@company.com | 30 days ago| today      | REFACTOR           |

  Scenario: Config değişikliğinde yeniden hesaplama
    Given Commit verileri DB'de mevcut (raw olarak)
    And Dashboard "churnThresholdDays = 21" ile görüntüleniyor
    When Admin global settings'ten churnThresholdDays = 14 yapar
    And Kullanıcı "Reanalyze" butonuna tıklar
    Then Sistem commit verilerini YENİDEN ÇEKMEZ
    And Sadece work type'lar yeni threshold ile hesaplanır
    And Daha önce REFACTOR olan bazı satırlar CHURN olur

  Scenario: Contribution Score Hesaplama
    Given Bir commit'te şu line değişiklikleri var:
      | work_type   | line_count |
      | NEW_WORK    | 50         |
      | REFACTOR    | 20         |
      | CHURN       | 10         |
      | HELP_OTHERS | 5          |
    When Contribution score hesaplanır
    Then Score = (50 * 1.0) + (20 * 0.8) + (10 * 0.7) + (5 * 1.1)
    And Score = 50 + 16 + 7 + 5.5 = 78.5
```

---

#### US-DA-021: PR Metrics - Runtime Calculation

**Başlık:** Engineering Manager olarak, PR review metrikleri (Time to First Review, Time to Merge, Review Coverage) görmek istiyorum, böylece code review süreçlerini optimize edebilirim.

**Story Points:** 5  
**Priority:** P1 - High

**Kabul Kriterleri (Gherkin Syntax):**

```gherkin
Feature: PR Metrics Runtime Calculation

  Scenario: Time to First Review
    Given PR #42 şu timeline'a sahip:
      | event      | timestamp           |
      | created    | 2026-01-20 09:00    |
      | reviewed   | 2026-01-20 14:00    |
    When timeToFirstReviewHours() çağrılır
    Then Result = 5 hours
    And firstReviewTargetHours = 4 ile karşılaştırıldığında "MISSED" (hedef aşıldı)

  Scenario: Time to Merge
    Given PR #42 şu timeline'a sahip:
      | event      | timestamp           |
      | created    | 2026-01-20 09:00    |
      | merged     | 2026-01-21 10:00    |
    When timeToMergeHours() çağrılır
    Then Result = 25 hours
    And mergeTimeTargetHours = 24 ile karşılaştırıldığında "MISSED"

  Scenario: PR Size Classification
    Given PR #42'nin commit'lerinden hesaplanan toplam:
      | additions  | 150 |
      | deletions  | 50  |
      | total      | 200 |
    And smallPrLines = 50, mediumPrMaxLines = 200, largePrLines = 400
    When PR size hesaplanır
    Then Size = "MEDIUM" (50 < 200 <= 200)

  Scenario: Review Coverage
    Given PR #42 için:
      | approvals              | 2 |
      | changes_requested      | 1 |
      | unique_reviewers       | 3 |
    When reviewerCount() ve approvalCount() çağrılır
    Then reviewerCount = 3
    And approvalCount = 2
    And Coverage = "GOOD" (2+ approval)
```

---

### 3.4 Epic: Analysis Lifecycle Management

---

#### US-DA-030: Analysis Status Yönetimi

**Başlık:** Sistem olarak, analysis lifecycle'ını doğru şekilde yönetmek istiyorum, böylece kullanıcılar her zaman güncel ve tutarlı durum bilgisi görebilir.

**Story Points:** 5  
**Priority:** P0 - Critical

**Kabul Kriterleri (Gherkin Syntax):**

```gherkin
Feature: Analysis Status Lifecycle

  Scenario Outline: Status Transitions
    Given DevelopmentAnalysis status = "<current_status>"
    When "<event>" gerçekleşir
    Then Status = "<new_status>"
    And <side_effect>

    Examples:
      | current_status | event              | new_status | side_effect                           |
      | PENDING        | Scheduler picks up | RUNNING    | Sync job başlar                       |
      | RUNNING        | Sync completes     | FINISHED   | lastSyncAt güncellenir                |
      | RUNNING        | Sync fails         | FAILED     | lastError set edilir                  |
      | FINISHED       | Scheduler triggers | RUNNING    | Delta sync başlar                     |
      | FAILED         | Retry triggered    | RUNNING    | Retry count artar                     |
      | FAILED         | Max retries        | DISABLED   | Scheduler durur, notification gönderir|
      | ANY            | User pauses        | PAUSED     | Scheduler durur                       |
      | PAUSED         | User resumes       | IDLE       | Scheduler tekrar aktif                |

  Scenario: Concurrent Protection
    Given DevelopmentAnalysis status = "RUNNING"
    When Scheduler tekrar aynı analysis'i seçer
    Then İkinci job başlamaz
    And Log: "Analysis {id} is already running, skipping"
```

---

## 4. TEKNİK GEREKSİNİMLER & KISITLAR

### 4.1 Veri Modeli (Entity Relationships)

```
┌─────────────────────────────────────────────────────────────────┐
│                     DevelopmentAnalysis                         │
├─────────────────────────────────────────────────────────────────┤
│ id: UUID (PK)                                                   │
│ datasourceId: UUID (FK → Datasource)                            │
│ name: String                                                    │
│ platform: GITHUB | GITLAB | BITBUCKET | AZURE_DEVOPS            │
│ selectionMode: ALL_ACCESSIBLE | FILTER_BY_ORG | SINGLE_REPO     │
│ organization: String (nullable, "*" for all)                    │
│ repositoryFullName: String (nullable, "*" for all)              │
│ status: PENDING | RUNNING | FINISHED | FAILED | PAUSED          │
│ settings: AnalysisSettings (embedded)                           │
│ exclusionConfig: ExclusionConfig (embedded)                     │
│ schedulerConfig: SchedulerConfig (embedded)                     │
└──────────────────────────────┬──────────────────────────────────┘
                               │ 1:N
              ┌────────────────┴────────────────┐
              │                                 │
              ▼                                 ▼
┌─────────────────────────┐         ┌─────────────────────────┐
│        Commit           │         │      PullRequest        │
├─────────────────────────┤         ├─────────────────────────┤
│ id: CommitSha (PK)      │         │ id: UUID (PK)           │
│ datasourceId: UUID      │         │ externalId: String      │
│ repositoryFullName: Str │◄────────│ commitShas: Set<String> │
│ message: String         │   N:M   │ state: OPEN|MERGED|CLOSED│
│ author: Contributor     │         │ reviews: List<Review>   │
│ parentShas: Set<String> │         │ mergeCommitSha: String  │
│ isMergeCommit: boolean  │         └─────────────────────────┘
│ fileChanges: List<FC>   │
│ rawJson: String (opt)   │
└──────────────────────────┘
              │ 1:N
              ▼
┌─────────────────────────┐
│      FileChange         │
├─────────────────────────┤
│ id: UUID (PK)           │
│ filePath: String        │
│ changeType: ADD|MOD|DEL │
│ changedLines: List<CL>  │ ◄── JSONB stored, blame data
└─────────────────────────┘
              │ 1:N
              ▼
┌─────────────────────────────────────┐
│         ChangedLine (Value Object)  │
├─────────────────────────────────────┤
│ lineNumber: int                     │
│ type: NEW | MODIFIED | DELETED      │
│ previousState: LineBlameState       │ ◄── null for NEW lines
│ currentState: LineBlameState        │ ◄── null for DELETED lines
└─────────────────────────────────────┘
              │
              ▼
┌─────────────────────────────────────┐
│    LineBlameState (Value Object)    │
├─────────────────────────────────────┤
│ content: String                     │
│ authorEmail: String                 │
│ commitSha: String                   │
│ commitDate: Instant                 │
└─────────────────────────────────────┘
```

### 4.2 API Endpoint Kontratları

#### 4.2.1 Analysis CRUD

```yaml
# Create Development Analysis
POST /api/v1/development-analyses
Request:
  datasourceId: uuid (required)
  name: string (required)
  platform: enum (required)
  selectionMode: enum (default: SINGLE_REPO)
  organization: string (optional)
  repositoryFullName: string (optional)
  repositoryUrl: string (optional)
  defaultBranch: string (default: main)
  settings: AnalysisSettings (optional, uses global defaults)
  exclusionConfig: ExclusionConfig (optional, uses global defaults)
  schedulerConfig: SchedulerConfig (optional, uses global defaults)
Response: 201 Created
  DevelopmentAnalysisResponse

# List Analyses
GET /api/v1/development-analyses
Query Params:
  page: int (default: 0)
  size: int (default: 20)
  status: enum[] (optional filter)
  platform: enum[] (optional filter)
Response: 200 OK
  PageResponse<DevelopmentAnalysisResponse>

# Get Single Analysis
GET /api/v1/development-analyses/{id}
Response: 200 OK
  DevelopmentAnalysisResponse

# Trigger Manual Sync
POST /api/v1/development-analyses/{id}/sync
Response: 202 Accepted
  { message: "Sync job queued", jobId: "..." }

# Trigger Reanalysis (recalculate metrics, no refetch)
POST /api/v1/development-analyses/{id}/reanalyze
Response: 202 Accepted
  { message: "Reanalysis job queued", jobId: "..." }
```

#### 4.2.2 SCM Integration

```yaml
# List Organizations
GET /api/v1/scm/{datasourceId}/organizations
Response: 200 OK
  OrganizationResponse[]

# List Repositories in Organization
GET /api/v1/scm/{datasourceId}/organizations/{orgId}/repositories
Query Params:
  query: string (optional, search)
  personal: boolean (default: false)
Response: 200 OK
  RepositoryResponse[]

# List All Accessible Repositories
GET /api/v1/scm/{datasourceId}/repositories
Query Params:
  query: string (optional, search)
Response: 200 OK
  RepositoryResponse[]

# Verify Repository Access
POST /api/v1/scm/{datasourceId}/verify-repository
Request:
  repositoryUrl: string (required)
Response: 200 OK
  RepositoryVerificationResponse:
    accessible: boolean
    organization: string
    repositoryName: string
    repositoryFullName: string
    defaultBranch: string
    visibility: PUBLIC | PRIVATE
    error: string (if not accessible)
```

### 4.3 Performans Kriterleri

| Metrik | Hedef | Kabul Edilebilir Max |
|--------|-------|----------------------|
| Repository verify response | < 500ms | 2s |
| Organization list | < 1s | 3s |
| Repository list (100 items) | < 1.5s | 5s |
| Single commit blame (avg file) | < 200ms | 1s |
| Initial sync (1000 commits) | < 5 min | 15 min |
| Incremental sync (10 commits) | < 30s | 2 min |
| Dashboard metrics load | < 1s | 3s |
| Reanalysis (no refetch) | < 30s | 2 min |

### 4.4 Güvenlik & KVKK/GDPR

| Gereksinim | Uygulama |
|------------|----------|
| Token Saklama | AES-256 encryption (be-macro-crypto modülü) |
| PII Koruma | Developer email/name hashleme opsiyonu |
| Audit Trail | Tüm analysis CRUD işlemlerinde createdBy/updatedBy |
| Data Retention | Configurable retention policy (default: 2 yıl) |
| Access Control | Datasource bazlı yetkilendirme (future: RBAC) |

---

## 5. MODÜL MİMARİSİ & SORUMLULUKLAR

### 5.1 Modül Dağılımı

```
┌────────────────────────────────────────────────────────────────────┐
│                         be-macro-server                            │
│  (API Gateway, Orchestration, Controllers)                         │
├────────────────────────────────────────────────────────────────────┤
│  ScmIntegrationController → Routes to correct integration          │
│  DevelopmentAnalysisController → CRUD + trigger operations         │
└─────────────────────────────────┬──────────────────────────────────┘
                                  │
          ┌───────────────────────┼───────────────────────┐
          │                       │                       │
          ▼                       ▼                       ▼
┌──────────────────┐   ┌──────────────────┐   ┌──────────────────────┐
│   be-macro-git   │   │ be-macro-integration-github │ │be-macro-integration-gitlab│
│                  │   │                  │   │                      │
│ ✓ Commit Entity  │   │ ✓ GitHub API     │   │ ✓ GitLab API         │
│ ✓ PR Entity      │   │ ✓ PR Handler     │   │ ✓ MR Handler         │
│ ✓ Blame Analysis │   │ ✓ Review Handler │   │ ✓ Approval Handler   │
│ ✓ JGit Operations│   │ ✓ Org Handler    │   │ ✓ Group Handler      │
│ ✓ FileChange     │   │ ✓ Repo Handler   │   │ ✓ Project Handler    │
└──────────────────┘   └──────────────────┘   └──────────────────────┘
          │                       │                       │
          └───────────────────────┼───────────────────────┘
                                  │
                                  ▼
                    ┌──────────────────────────┐
                    │ be-macro-integration-core │
                    │                          │
                    │ ✓ IntegrationAdapter     │
                    │ ✓ Common DTOs            │
                    │ ✓ HTTP Client            │
                    │ ✓ Rate Limit Handler     │
                    └──────────────────────────┘
```

### 5.2 Veri Akış Diyagramı

```
[1. DISCOVERY PHASE]
User → Wizard → ScmIntegrationAdapter
                      │
         ┌────────────┴────────────┐
         ▼                         ▼
   GitHubService              GitLabService
         │                         │
         └────────────┬────────────┘
                      ▼
            OrganizationResponse[]
            RepositoryResponse[]
                      │
                      ▼
[2. ANALYSIS CREATION]
User confirms → DevelopmentAnalysisService.create()
                      │
                      ▼
            DevelopmentAnalysis (PENDING)
                      │
                      ▼
[3. SYNC PHASE - Async]
AnalysisScheduler picks up PENDING analysis
                      │
         ┌────────────┴────────────┐
         ▼                         ▼
   CommitSyncJob              PullRequestSyncJob
   (uses JGit)                (uses Platform API)
         │                         │
         ▼                         ▼
   Commit + FileChange +       PullRequest + Review
   ChangedLine (raw)
         │                         │
         └────────────┬────────────┘
                      ▼
            DevelopmentAnalysis (FINISHED)
                      │
                      ▼
[4. METRIC CALCULATION - On Demand]
Dashboard request → MetricCalculationService
                      │
                      ▼
            Read raw Commit/FileChange
            Apply EffectiveSettings
            Calculate WorkType per line
            Aggregate metrics
                      │
                      ▼
            MetricResponse (not persisted)
```

---

## 6. EKSİK PARÇALAR & AÇIK SORULAR

Analizi tamamlamak için aşağıdaki konularda netlik gerekiyor:

### 6.1 Kritik Kararlar

| # | Soru | Bağlam | Önerilen Yanıt |
|---|------|--------|----------------|
| Q1 | ~~**Separate Analysis için organizasyon bazlı mı repo bazlı mı ayrılmalı?**~~ | ✅ **ÇÖZÜLDÜ**: Kullanıcıya seçim sunulur. "By Organizations" veya "By Repositories" dallanma seçeneği wizard'da gösterilir. Bkz: Section 3.3 | Kullanıcı seçer: Org bazlı veya Repo bazlı |
| Q2 | **Commit-PR ilişkisi nasıl kurulacak?** | PR'daki commit'ler merge commit'ten mi takip edilecek, yoksa API'dan commit list mi çekilecek? | API'dan commit list çekilmeli (merge commit sonrası squash olabilir) |
| Q3 | **Fork repository'ler nasıl ele alınacak?** | Fork'tan gelen PR'lar hangi analysis'e dahil? | Fork PR'ları target repo'nun analysis'ine dahil |
| Q4 | **Revert commit'ler nasıl işlenecek?** | "Revert X" commit'leri metrikte negatif mi, yoksa ignore mu? | isReverted flag ile işaretle, optional exclude |
| Q5 | **Multi-tenant / team isolation?** | Aynı repo'ya farklı ekipler farklı config ile analiz yapabilir mi? | MVP'de hayır, tek config per repo. V2'de team override |

### 6.2 Teknik Araştırma Gereken Konular

| # | Konu | Neden | Etki |
|---|------|-------|------|
| R1 | JGit shallow clone performansı | Initial sync süresini belirler | Büyük repo'larda user experience |
| R2 | JSONB vs normalized table for changedLines | Blame verisi çok büyüyebilir | Storage cost vs query performance |
| R3 | GitLab MR vs GitHub PR farklılıkları | Approval flow farklı | Integration adapter design |
| R4 | Bitbucket workspace vs organization | Bitbucket API yapısı farklı | Selection mode mapping |

### 6.3 UX Kararları

| # | Soru | Seçenekler |
|---|------|------------|
| U1 | "All Accessible" info card'da ne gösterilmeli? | A) Sadece repo sayısı B) Org breakdown C) Sample repo listesi |
| U2 | Analysis kartlarında hangi metrikler öne çıkmalı? | A) Commit count + PR count B) Top contributors C) Work type pie chart |
| U3 | Sync progress nasıl gösterilmeli? | A) Simple spinner B) Detailed progress (% + commits fetched) C) Log stream |

---

## 7. APPENDIX

### A. Glossary

| Terim | Tanım |
|-------|-------|
| **Blame** | Bir dosyanın her satırını en son kimin, hangi commit'te değiştirdiğini gösteren Git komutu |
| **Churn** | Aynı kişinin kısa süre içinde (threshold) aynı kodu tekrar değiştirmesi |
| **Help Others** | Başka birinin yazdığı kodu kısa süre içinde düzeltme/iyileştirme |
| **Refactor** | Eski kodu (threshold dışı) yeniden düzenleme |
| **New Work** | Tamamen yeni satır ekleme |
| **Development Analysis** | Bir veya birden fazla repository'nin commit/PR metriklerini toplayan analiz birimi |

### B. Related Documents

- [Metric Collector Design](./architecture/metric_collector_design.md)
- Figma UI Mockups (link TBD)
- API Swagger Documentation (link TBD)

### C. Revision History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0 | 2026-01-23 | Tech BA | Initial draft |
| 1.1 | 2026-01-23 | Tech BA | Added: Wizard step-by-step configuration (Section 3), Separate Analysis branching logic (By Organizations vs By Repositories), UI State Machine diagram, Q1 resolved |

---

**Doküman Sonu**

> **Sonraki Adımlar:**
> 1. Paydaş review meeting'i planla
> 2. Q1-Q5 sorularını product owner ile netleştir
> 3. R1-R4 teknik spike'ları backlog'a ekle
> 4. UI mockup review'u için tasarım ekibiyle sync
