# DORA Metrikleri Entegrasyonu - Teknik Tasarım

**Doküman Versiyonu:** 1.0  
**Tarih:** 17 Şubat 2026  
**Durum:** TASLAK

---

## 1. YÖNETİCİ ÖZETİ

Bu doküman, **DORA (DevOps Research and Assessment)** metriklerinin BE-MACRO sistemine nasıl entegre edileceğini tanımlar.

### 1.1 Kritik Kısıt

> **ÖNEMLİ**: DORA metrikleri için **yeni veri çekimi yapılmayacaktır**. Development Analysis tarafından zaten parse edilmiş ve veritabanında saklanan **commit** ve **pull request** verileri kullanılacaktır. Git platformlarına (GitHub, GitLab vb.) tekrar gidilerek veri çekilmeyecektir.

### 1.2 DORA Metrikleri Özeti

| DORA Metrik | Tanım | Bizim Veri Kaynağımız |
|-------------|-------|------------------------|
| **Deployment Frequency** | Deploy sıklığı | Merge edilen PR sayısı (deployment proxy) |
| **Lead Time for Changes** | Commit'ten production'a süre | PR creation → merge süresi |
| **Change Failure Rate** | Başarısız deploy oranı | Revert oranı (revert PR / merged PR) |
| **Mean Time to Recovery** | Hata kurtarma süresi | Revert PR creation → fix merge süresi |

---

## 2. MEVCUT VERİ YAPISI

### 2.1 Development Analysis Veri Modeli

Development Analysis, aşağıdaki verileri **zaten** saklamaktadır:

```
DevelopmentAnalysis (id, datasourceId, repositoryFullName, ...)
    │
    ├── commits (CommitJpaEntity)
    │   ├── sha, authorDate, committerDate
    │   ├── isMergeCommit, isRevertCommit, isReverted
    │   ├── revertedCommitSha, revertedByCommitSha
    │   └── branchName, repositoryFullName
    │
    └── pull_requests (PullRequestJpaEntity)
        ├── state (DRAFT, OPEN, CLOSED, MERGED)
        ├── createdAt, mergedAt, closedAt
        ├── revert, revertedRef
        ├── draft, mergeCommitSha
        └── targetBranch (genelde main/master)
```

### 2.2 DORA İçin Kullanılacak Alanlar

| DORA Metrik | Commit Alanları | PR Alanları |
|-------------|-----------------|-------------|
| Deployment Frequency | - | `state=MERGED`, `mergedAt` |
| Lead Time for Changes | `authorDate` (ilk commit) | `createdAt`, `mergedAt` |
| Change Failure Rate | `isRevertCommit`, `isReverted` | `revert=true` |
| MTTR | - | Revert PR'ların `createdAt` → fix PR `mergedAt` |

---

## 3. DORA METRİK HESAPLAMA MANTIĞI

### 3.1 Deployment Frequency

**Tanım**: Belirli bir dönemde (haftalık/aylık) kaç kez "deploy" yapıldığı.

**Proxy**: Merge edilen PR sayısı. Her merge = main/master'a kod girişi = deployment benzeri olay.

**Hesaplama**:
```
Deployment Frequency = COUNT(PR WHERE state=MERGED AND mergedAt IN [startDate, endDate])
```

**Granülarite**: Günlük, haftalık, aylık aggregation.

**Veri Kaynağı**: `PullRequestRepository.find()` — `state=MERGED`, `mergedAtFrom`, `mergedAtTo` filtreleri gerekli.

> **Not**: `PullRequestFilterCriteria` şu an `createdAtFrom/To` destekliyor. `mergedAtFrom/To` eklenmesi gerekecek.

### 3.2 Lead Time for Changes

**Tanım**: Kod değişikliğinin production'a ulaşması için geçen süre.

**Proxy**: PR creation → merge süresi (PR cycle time). İlk commit'ten merge'e alternatif olarak da hesaplanabilir.

**Hesaplama**:
```
Lead Time (saat) = mergedAt - createdAt
Ortalama Lead Time = AVG(mergedAt - createdAt) for merged PRs in period
```

**Veri Kaynağı**: `PullRequest` entity — `createdAt`, `mergedAt` zaten mevcut. `PullRequest.timeToMergeHours()` metodu var.

### 3.3 Change Failure Rate

**Tanım**: Deploy'ların yüzde kaçının başarısız olduğu.

**Proxy**: Revert oranı. Revert PR = önceki deploy'un "geri alınması" = başarısız deploy sayılabilir.

**Hesaplama**:
```
Change Failure Rate = (Revert PR sayısı / Toplam merged PR sayısı) × 100
```

**Revert tespiti**:
- PR entity: `revert=true` veya `revertedRef` dolu
- Commit entity: `isRevertCommit=true`

**Veri Kaynağı**: `PullRequest` — `revert` flag. Merge edilen PR'lar içinden revert olanları say.

### 3.4 Mean Time to Recovery (MTTR)

**Tanım**: Bir hata/incident'tan kurtulmak için geçen ortalama süre.

**Proxy**: Revert PR'dan sonra "fix" PR'ın merge edilmesine kadar geçen süre.

**Hesaplama**:
1. Revert PR'ları tespit et (`revert=true`, `mergedAt` dolu)
2. Her revert için `revertedRef` ile revert edilen commit/PR'ı bul
3. Aynı scope'ta, revert'ten sonra merge edilen ilk "fix" PR'ı bul (revert PR'ın `mergedAt`'ından sonra)
4. MTTR = fix PR `mergedAt` - revert PR `mergedAt`

**Alternatif (basitleştirilmiş)**: Revert PR merge → aynı dosya/repo'da sonraki merge arası süre. Veya sadece "revert PR merge'den sonraki ilk merge" süresi.

**Not**: MTTR tam doğruluk için incident başlangıç/bitiş zamanı gerektirir. Commit/PR verisiyle sadece proxy hesaplanabilir.

---

## 4. MİMARİ YAKLAŞIM

### 4.1 DORA = Derived Metrics (Türetilmiş Metrikler)

DORA metrikleri **ayrı bir analiz tipi** değil, **Development Analysis verisinden türetilen** metriklerdir.

```
┌─────────────────────────────────────────────────────────────────────────┐
│                    DORA METRİKLERİ VERİ AKIŞI                           │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                         │
│   DevelopmentAnalysis (mevcut)                                          │
│         │                                                               │
│         │  commits, pull_requests (DB'de zaten var)                     │
│         ▼                                                               │
│   ┌─────────────────┐                                                  │
│   │ DoraMetrics     │  ← YENİ: Commit/PR verisinden hesaplama           │
│   │ Calculator      │     (fetch YOK, sadece read + aggregate)          │
│   └────────┬────────┘                                                  │
│            │                                                           │
│            ▼                                                           │
│   ┌─────────────────┐     ┌─────────────────┐                         │
│   │ DORA Scorecard  │     │ DORA Trend      │   Widget'lar             │
│   │ Widget          │     │ Widget          │                          │
│   └─────────────────┘     └─────────────────┘                         │
│                                                                         │
└─────────────────────────────────────────────────────────────────────────┘
```

### 4.2 Neden Ayrı "DORA Analysis" Değil?

- DORA verisi **Development Analysis'ın commit/PR verisinden** türetiliyor
- Yeni sync, yeni entity, yeni tablo gerekmez
- TeamMetricProvider zaten Development Analysis'ı source olarak kullanıyor
- DORA widget'ları `contextType=DEVELOPMENT` ile mevcut widget altyapısına eklenir

### 4.3 TeamMetricProvider ile İlişki

TeamMetricSource `AnalysisType` enum'unda şu an: `DEVELOPMENT`, `SPECIFICATION`.

**Seçenek A**: `DORA` eklemek — DORA ayrı analiz değil, DEVELOPMENT'ın alt kümesi olduğu için mantıksız.

**Seçenek B**: DORA widget'ları DEVELOPMENT context'inde sunulur. TeamMetricProvider → DEVELOPMENT source → aynı analysisId ile DORA widget'ları da çalışır.

**Öneri**: Seçenek B. DORA, Development Analysis detay sayfasında ve Team dashboard'da görüntülenebilir.

---

## 5. UYGULAMA PLANI

### 5.1 Faz 1: Altyapı (Backend)

| Adım | Açıklama | Dosya/Modül |
|------|----------|-------------|
| 1.1 | `PullRequestFilterCriteria`'a `mergedAtFrom`, `mergedAtTo`, `mergedOnly` ekle | be-macro-git |
| 1.2 | `PullRequestSpecificationFactory`'da mergedAt filtrelerini uygula | be-macro-git |
| 1.3 | `PullRequestField` enum'a `MERGED_AT` ekle (varsa atla) | be-macro-git |
| 1.4 | `DoraMetricsCalculator` service oluştur | be-macro-git |
| 1.5 | `DoraMetricsResult` value object (deploymentFreq, leadTimeHours, changeFailureRate, mttrHours) | be-macro-git |

### 5.2 Faz 2: Widget'lar

| Adım | Açıklama | Widget Type |
|------|----------|-------------|
| 2.1 | `DoraScorecardWidgetProvider` — 4 metrik kartı | `DORA_SCORECARD` |
| 2.2 | `DoraTrendWidgetProvider` — Zaman serisi (haftalık/aylık trend) | `DORA_TREND` |
| 2.3 | `GitWidgetType` enum'a DORA tiplerini ekle | - |
| 2.4 | Widget registry'ye kaydet | be-macro-git |

### 5.3 Faz 3: API ve Entegrasyon

| Adım | Açıklama |
|------|----------|
| 3.1 | Metrics API'de DORA widget'larını expose et (`/metrics/DORA_SCORECARD` vb.) |
| 3.2 | Development Analysis detay sayfası UI'da DORA bölümü (frontend ayrı task) |
| 3.3 | Team dashboard'da DORA kartları (provider'dan gelen DEVELOPMENT source üzerinden) |

---

## 6. DETAYLI TASARIM

### 6.1 DoraMetricsCalculator

```java
/**
 * DORA metriklerini Development Analysis'ın mevcut commit/PR verisinden hesaplar.
 * Harici veri çekimi YAPMAZ - sadece repository'den okur.
 */
@Service
public class DoraMetricsCalculator {

    private final PullRequestRepository pullRequestRepository;
    private final CommitRepository commitRepository;
    private final DevelopmentAnalysisRepository analysisRepository;

    public DoraMetricsResult calculate(UUID analysisId, LocalDate startDate, LocalDate endDate) {
        // 1. Merged PR'ları getir (mergedAt aralığında)
        // 2. Deployment Frequency = merged PR count (günlük/haftalık/aylık aggregate)
        // 3. Lead Time = AVG(mergedAt - createdAt)
        // 4. Change Failure Rate = revert PR count / merged PR count
        // 5. MTTR = revert → fix süresi (varsa)
        return result;
    }
}
```

### 6.2 PullRequestFilterCriteria Genişletmesi

```java
// Eklenecek alanlar:
private final Instant mergedAtFrom;
private final Instant mergedAtTo;
private final Boolean mergedOnly;  // true ise state=MERGED
```

### 6.3 DoraMetricsResult

```java
public record DoraMetricsResult(
    double deploymentFrequencyPerWeek,   // haftalık ortalama merge sayısı
    double leadTimeHours,                 // ortalama saat
    double changeFailureRatePercent,     // 0-100
    Double mttrHours,                     // null olabilir (yeterli revert verisi yoksa)
    int mergedPrCount,
    int revertPrCount,
    LocalDate startDate,
    LocalDate endDate
) {}
```

### 6.4 Widget Request/Response

Mevcut `WidgetRequest` (analysisId, dateRange, filters) kullanılır. Ek filtre gerekmez.

Response: `ScorecardWidgetData` veya özel `DoraWidgetData` — 4 metrik kartı.

---

## 7. SINIRLAMALAR VE NOTLAR

### 7.1 Proxy Sınırlamaları

| DORA Metrik | Gerçek Anlamı | Bizim Proxy | Sınırlama |
|-------------|---------------|-------------|-----------|
| Deployment Frequency | Gerçek deploy sayısı | Merge sayısı | Merge ≠ deploy; multi-env deploy'lar sayılmaz |
| Lead Time | Commit → production | PR creation → merge | Merge → production arası yok |
| Change Failure Rate | Deploy failure % | Revert % | Revert ≠ her zaman failure; hotfix revert'ler farklı |
| MTTR | Incident → restore | Revert → fix | Tam incident timeline yok |

### 7.2 Çoklu Repo / ALL_ACCESSIBLE

Development Analysis `selectionMode=ALL_ACCESSIBLE` veya `FILTER_BY_ORG` ise birden fazla repo vardır. DORA metrikleri tüm merged PR'lar üzerinden aggregate edilir. Repo bazlı breakdown opsiyonel (ileride).

### 7.3 Draft ve Closed PR'lar

DORA için sadece **merged** PR'lar kullanılır. `includeDraftPrs`, `includeClosedPrs` ayarları PR listesi için geçerli; DORA'da zaten merged filtresi var.

---

## 8. ÖZET

| Konu | Karar |
|------|-------|
| Veri kaynağı | Development Analysis commit/PR tabloları (mevcut) |
| Yeni fetch | Yok |
| Yeni tablo | Yok |
| Yeni entity | Yok (DoraMetricsResult sadece DTO) |
| Modül | be-macro-git (DoraMetricsCalculator, DORA widget'ları) |
| Context | DEVELOPMENT |
| TeamMetricProvider | Değişiklik yok; DORA, DEVELOPMENT source üzerinden erişilir |

---

## 9. REFERANSLAR

- [Development Analysis Requirements](../be-macro-docs/requirements/development-analysis-requirements.md)
- [Widget Architecture](../be-macro-widget/docs/WIDGET_ARCHITECTURE.md)
- [Team Metric Provider](../be-macro-organization/docs/TEAM_METRIC_PROVIDER.md)
- [Accelerate - DORA Metrics](https://cloud.google.com/blog/products/devops-sre/using-the-four-keys-to-measure-your-devops-performance)
