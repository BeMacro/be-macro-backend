# be-macro-git – Ölü / Atıl Kod Analizi

**Amaç:** Kullanılmayan, eskimiş veya tekrarlayan iş mantığını tespit etmek.  
**Mantık:** En iyi kod, yazmadığımız koddur.

---

## 1. Kesin kullanılmayan (no usage)

### 1.1 `Assert` (domain/exception)
- **Dosya:** `com.bemacro.git.domain.exception.Assert`
- **Durum:** Hiçbir yerde çağrılmıyor (sadece kendi Javadoc örneklerinde geçiyor).
- **Öneri:** Kaldırılabilir. İleride validation ihtiyacı olursa tekrar eklenebilir veya `Objects.requireNonNull` / manuel kontroller kullanılabilir.

### 1.2 `AnalysisMode` enum (valueobject/constants)
- **Dosya:** `com.bemacro.git.domain.valueobject.constants.AnalysisMode`
- **Durum:** Enum değerleri (COMBINED, SEPARATE) hiç kullanılmıyor. `DevelopmentAnalysisService` içinde yalnızca string `"ORGANIZATIONS"` / `"REPOSITORIES"` kullanılıyor.
- **Öneri:** Kaldırılabilir. Aynı mantık string ile yürüyor.

### 1.3 `SeparateBy` enum (valueobject/constants)
- **Dosya:** `com.bemacro.git.domain.valueobject.constants.SeparateBy`
- **Durum:** Enum (ORGANIZATIONS, REPOSITORIES) hiç referans edilmiyor; sadece string karşılaştırmaları var.
- **Öneri:** Kaldırılabilir.

### 1.4 `DevelopmentAnalysisRuleConfigRepository.findByDevelopmentAnalysisId`
- **Durum:** Port ve adapter’da tanımlı ama hiçbir yerde çağrılmıyor. Sadece `saveAll` ve `deleteByDevelopmentAnalysisId` kullanılıyor.
- **Öneri:** Interface ve adapter’dan `findByDevelopmentAnalysisId` kaldırılabilir (okuma artık bottleneck-core `rule_selections` üzerinden).

### 1.5 `PrBottleneckRepository.findById(UUID id)`
- **Durum:** Port ve adapter’da var; hiçbir servis veya controller çağırmıyor.
- **Öneri:** Kaldırılabilir.

### 1.6 `PrBottleneckJpaRepository.findByAnalysisIdAndBottleneckType`
- **Durum:** Sadece JPA repository’de tanımlı; port’a taşınmamış, hiçbir yer çağırmıyor.
- **Öneri:** Kaldırılabilir (ölü altyapı metodu).

---

## 2. Çift yazma / eskimiş iş akışı (uyarı)

### 2.1 Kural override’ları: git vs bottleneck-core
- **Git tarafı:** `DevelopmentAnalysisService.handleBottleneckOverrides()` → `development_analysis_rule_configs` tablosuna yazıyor (create/update analysis sırasında).
- **Bottleneck tarafı:** `RuleOverrideController` → `rule_selections` tablosuna yazıyor (bottleneck-core API).
- **Okuma:** `BottleneckDetectionService` sadece bottleneck-core’dan (`rule_selections`) okuyor.
- **Sonuç:** UI, development analysis create/update ile override gönderirse veri sadece `development_analysis_rule_configs`’ta kalıyor; bottleneck tespiti `rule_selections`’a baktığı için bu override’ları görmez. İki farklı “kaynak” var; biri (git tablosu) tespit tarafından kullanılmıyor.
- **Öneri:**  
  - Ya UI tamamen bottleneck API’sine (`/api/v1/bottleneck/analyses/{id}/rule-overrides`) yönlendirilmeli ve git’teki `handleBottleneckOverrides` + `development_analysis_rule_configs` yazma kaldırılmalı,  
  - Ya da git’te kaydederken aynı anda bottleneck-core’un `rule_selections`’ına da yazılacak şekilde senkronize edilmeli.  
  Şu anki haliyle “eski” / tutarsız bir akış var; ürün kararı ile tek kaynağa indirgenmeli.

---

## 3. Kullanılan (temizlenmemeli)

- **CommitField, ExcludedCommitField, PullRequestField:** Specification / query katmanında kullanılıyor.
- **ChartDataField, TableColumnKey:** Widget provider’larda kullanılıyor.
- **BlameException, CommitAnalysisException, RepositoryCloneException, CommitNotFoundException, GitErrorCode:** Kullanılıyor.
- **AnalysisSettings, DevelopmentAnalysisSettingsSnapshot, GlobalDevelopmentAnalysisSettings:** Aktif kullanımda.
- **PrBottleneck, PrBottleneckRepository (findByPrId, findByPrIdAndBottleneckType, findByAnalysisIdAndDateRange, save, saveAll, deleteByPrIdAndBottleneckType):** Kullanılıyor.
- **DevelopmentAnalysisRuleConfig + repository (saveAll, deleteByDevelopmentAnalysisId):** Create/update/delete analysis akışında kullanılıyor; sadece `findByDevelopmentAnalysisId` ölü.

---

## 4. Diğer modül (sadece bilgi)

- **be-macro-settings-model:** `RuleOverrideConfig` – backend’de referans yok; UI veya eski API sözleşmesi için kalmış olabilir. İstenirse settings-model tarafında da temizlik yapılabilir.

---

## 5. Yapılan / önerilen temizlik özeti

| Öğe | Aksiyon |
|-----|--------|
| `Assert.java` | Kaldır (no usage). |
| `AnalysisMode.java` | Kaldır (no usage). |
| `SeparateBy.java` | Kaldır (no usage). |
| `findByDevelopmentAnalysisId` (rule config repo) | Interface + adapter’dan kaldır. |
| `PrBottleneckRepository.findById` | Interface + adapter’dan kaldır. |
| `PrBottleneckJpaRepository.findByAnalysisIdAndBottleneckType` | Metodu kaldır. |
| Kural override çift yazma | Ürün kararı: tek kaynak (bottleneck API veya git’te senkronize yazma). |

Bu rapor, migration temizliğiyle aynı titizlikte “yazmadığımız kod” prensibine göre hazırlandı. Temizlik adımlarını uyguladıktan sonra derleme ve ilgili testler çalıştırılmalıdır.
