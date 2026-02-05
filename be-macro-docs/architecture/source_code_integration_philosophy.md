# Source Code Integration: Felsefe ve Bağımlılık Yönü

Bu dokümanda BE-MACRO tarafında **kaynak kod** (commit, PR, repo listesi) verisinin nasıl çekildiği, port/adapter felsefesi ve çoklu repo/tek analiz orkestrasyonu özetlenir. Metric Collector tasarımından (raw data, normalization, custom REST) ilham alınır; ancak BE-MACRO kendi unique yapısını kurar.

---

## 1. Temel Felsefe

### 1.1 Kim Ne Yapar?

| Katman | Sorumluluk | Bağımlılık yönü |
|--------|------------|------------------|
| **be-macro-git (core)** | Use case sahibi: "Commit/PR toplamam lazım." Port'u **tanımlar** (ScmIntegrationPort). DTO'yu alır → entity'ye map eder → DB'ye yazar. | Sadece **port arayüzü** + **integration-core DTO'ları** (PullRequestResponse, RepositoryResponse, vb.). **Asla** integration-github / integration-gitlab gibi modüllere **doğrudan** bağımlı olmaz. |
| **be-macro-server (adapter)** | Port'u **implement eder**. Git'in "bana PR listesi ver" talebini karşılamak için ilgili integration servisine (GitHubService, GitLabService, vb.) gider; REST çağrısı yapan taraf **server'daki adapter**'dır, git değil. | Server → git (port arayüzü), Server → integration-* (servisleri kullanır). |
| **be-macro-integration-*** | Sadece platforma (REST) gider; parametre alır, **DTO döner**. Entity, DB, "hangi analiz" bilmez. | Sadece integration-core (ortak DTO/HTTP). |

**Önemli:** ScmIntegrationPort **integration yapısına gitmez**. Port, **git (core) tarafında tanımlıdır**; "giden" taraf **adapter (server)**'dır. Yani bağımlılık yönü: **core port'u tanımlar, adapter port'u doldurur ve integration'a gider.**

### 1.2 Paylaşım Mantığı (Contract)

- **Contract = DTO.** Ortak dil `integration-core` içindeki modellerdir: `PullRequestResponse`, `CommitResponse`, `RepositoryResponse`, `OrganizationResponse`.
- Integration modülleri bu DTO'ları doldurur; git modülü bu DTO'ları okuyup kendi entity'lerine (Commit, PullRequest, vb.) map eder ve saklar.
- Böylece: "Nasıl gidip geliyoruz?" → Core "şu DTO ile veri isterim" der; adapter "ben bu DTO'yu integration'dan getiriyorum" der. Tek paylaşılan şey DTO'dur.

---

## 2. PR / Commit Çekme Akışı

1. **Tetikleyici:** Analiz oluşturulduğunda veya manuel/scheduled sync.
2. **Orkestratör:** `AnalysisSyncService` (be-macro-git).
   - Hangi repoların sync edileceğini belirler: `getRepositoriesToSync(analysis, token)` → `ScmIntegrationPort.listRepositories` veya `listAccessibleRepositories` (moda göre).
   - **Her repo için** sırayla:
     - `CommitCollectionUseCase.collectCommits(...)` → içeride gerekirse `ScmIntegrationPort` kullanılmaz; commit'ler JGit ile local clone üzerinden toplanır.
     - `PullRequestCollectionUseCase.collectPullRequests(...)` → **ScmIntegrationPort.fetchPullRequests(token, platform, owner, repo, state)** çağrılır.
3. **Adapter (server):** `ScmIntegrationAdapter.fetchPullRequests` platforma göre (GITHUB, GITLAB, vb.) ilgili integration servisine yönlendirir.
4. **Integration:** GitHub/GitLab/… REST API'yi çağırır; **pagination** bu katmanda (ör. GitHub handler'da sayfa sayfa istek) yapılır; sonuç **List&lt;PullRequestResponse&gt;** olarak döner.
5. **Git (core):** Gelen DTO listesini entity'ye map eder, upsert eder, DB'ye yazar.

Yani: **Pagination**, integration (veya adapter) tarafında yapılır; core tek seferde "bu repo için tüm PR'lar" listesini alır (liste büyük olsa da adapter/integration sayfalayıp birleştirir).

---

## 3. Çoklu Repo / Tek Analiz

- Bir **development analysis** tek repo (SINGLE_REPO), bir org altındaki repolar (FILTER_BY_ORG) veya token'ın erişebildiği tüm repolar (ALL_ACCESSIBLE) kapsamında olabilir.
- **Orkestrasyon:** `AnalysisSyncService` önce `getRepositoriesToSync` ile o analize ait repo listesini alır (port üzerinden); sonra **her repo için** ayrı ayrı `collectCommits` ve `collectPullRequests` çağrısı yapar.
- Sonuçlar aynı `developmentAnalysisId` altında toplanır; filtreleme (org/repo prefix) widget ve raporlama tarafında `CommitFilterCriteria` / `PullRequestFilterCriteria` ile yapılır.

Bu yapı, "birden fazla repo veya organizasyonu tek bir development analizi üzerinden birleştirme" ihtiyacını karşılar; pagination ve repo listesi port üzerinden ve adapter/integration tarafında tutarlı şekilde yönetilir.

---

## 4. Özet Tablo

| Konu | Karar |
|------|--------|
| Port nerede? | **be-macro-git** (core). ScmIntegrationPort. |
| Port kime gider? | Port "bir yere gitmez"; **implementor (server)** portu doldurur ve integration servislerini çağırır. |
| DTO nerede? | **integration-core**. Core sadece bu DTO'lara bağımlı. |
| Pagination | Adapter/Integration katmanında (repo bazlı çağrı; API sayfalaması integration'da). |
| Çoklu repo | AnalysisSyncService repo listesini port ile alır; her repo için fetch commit + fetch PR. |

Bu felsefeye göre ScmIntegrationPort'un "integration yapısına gitmesi" doğru değildir: **git, sadece port arayüzüne ve DTO'ya bağımlıdır; integration'a giden taraf her zaman adapter (server) ve onun kullandığı integration servisleridir.**

---

## 5. Referans: Metric Collector (GitWiser + Addons) Felsefesi

Aynı proje ailesindeki **metric-collector** (qa-dashboard, GitWiser, addons) yapısı incelendiğinde özet akış şöyledir. BE-MACRO bunun kopyası değildir; kendi port/adapter yapısını kullanır; aşağıdaki özet sadece “nasıl bir paylaşım/orchestration felsefesi var” anlamında referanstır.

### 5.1 Roller

| Bileşen | Görevi |
|--------|--------|
| **qa-dashboard** | Ana uygulama. Datasource CRUD ve “field data” (ör. analiz listesi, repo listesi) için **Addons** API’yi çağırır (Feign: `PlatformAddonsClient`). Git analizleri ve widget verisi için **GitWiser** API’yi çağırır (`GitWiserClient`). Yani dashboard hem addons’a hem GitWiser’a gider; **orkestratör** rolündedir. |
| **qa-dashboard-addons** | Merkezi addon API. `addonType` (github, gitlab, bitbucket, …) ile yönlendirme yapar. Datasource CRUD, test connection, field data (repo/org listesi), ve **PR sayfalı veri** gibi istekleri ilgili addon client’a iletir. |
| **qa-dashboard-addons-clients** | Addon başına modül (github, gitlab, azuredevops, …). Her biri kendi REST client’ı, handler’ları (RepositoryHandler, ClosedPullRequestsHandler, CommitHandler, vb.) ve DataSource entity’si ile platforma gidip **DTO/response** döner. Pagination (ör. PR için sayfa boyutu) addon client içinde yönetilir. |
| **qa-dashboard-gitwiser** | Git analizi ve PR analytics use case’inin sahibi. Commit için JGit + clone kullanır. **PR verisi ve datasource bilgisi için Addons’ı tüketici olarak kullanır:** `PlatformAddonsClient.getDataSource(...)`, `addonsClient.getPullRequest(addonPathName, pullAnalyticsPageRequest)`. Yani GitWiser **doğrudan GitHub/GitLab’a gitmez**; addons API’ye gider; addons da ilgili addon client üzerinden platforma gider. |

### 5.2 PR Çekme ve Search (Metric Collector)

- **PR:** GitWiser içindeki `PullAnalyticsProcessTask` / `PullRequestStatusCheckerTask`, sayfa bazlı (`PullAnalyticsPageRequest`, `itemsPerPage`) **addons**’a istek atar; addons da addon client (ör. GitHub) ile REST’e gidip PR listesini getirir. Pagination ve rate limit addon client tarafında ele alınır.
- **Search / field data:** Dashboard veya GitWiser “analyses” / repo listesi istediğinde yine addons’ın field/datasource endpoint’leri kullanılır; addon client repo/organization listesini platformdan çekip döner.

### 5.3 BE-MACRO ile Fark (Unique Yapı)

- **Metric Collector:** Dashboard → Addons (veya GitWiser). GitWiser → **Addons** (PR, datasource). Addons → Addon clients → REST. Yani “SCM verisi” addons üzerinden tek bir API ile tüketilir.
- **BE-MACRO:** Core (**be-macro-git**) port’u **tanımlar** (ScmIntegrationPort); **implementor** **be-macro-server**’daki adapter’dır. Adapter doğrudan **integration modüllerini** (GitHubService, GitLabService, …) çağırır; ayrı bir “addons” HTTP katmanı yok. Contract yine DTO (integration-core); pagination ve repo/PR çekme integration (veya adapter) tarafında.  
- Sonuç: BE-MACRO’da “GitWiser’ın addons’a gitmesi” benzeri bir katman yok; **git modülü sadece port’a gider**, adapter integration’a gider. Böylece core hiçbir zaman “integration yapısına” veya harici bir addon API’ye bağımlı olmaz; sadece port + DTO’ya bağımlıdır.
