# MVP Regresyon ve Darboğaz Analizi

**Amaç:** Çalışır, stabil bir versiyona (bebek yapı) geçiş öncesi; mimari ve kod gözüyle riskleri, darboğazları ve “yazmadığım kod” prensibine uygun bakım maliyetlerini tespit etmek.  
**Kapsam:** Kod değişikliği yapılmadan analiz only.

---

## 1. Kritik regresyon riskleri

### 1.1 Global settings: NPE riski (`updateGlobalSettings`)

**Dosya:** `be-macro-git/.../GlobalSettingsService.java`  
**Satırlar:** 51–73

- **EfficiencySettings** için null kontrolü var (37–39); **PrSettings**, **ExclusionSettings**, **WorkScheduleSettings** için yok.
- `settings.getPrSettings()`, `settings.getExclusionSettings()`, `settings.getWorkScheduleSettings()` doğrudan kullanılıyor.
- **Risk:** DB’de bu ilişkiler null ise (migration hatası, manuel müdahale veya V18’de “fresh install” senaryosunda row yoksa) **NullPointerException**.
- **MVP etkisi:** İlk PUT global settings veya belirli ortamlarda uygulama 500 dönebilir.

**Öneri (ileride):** Her alt settings için `getX() == null` ise `new X()` set et veya tek bir “ensureSubSettings()” ile toplu null-safe init.

---

### 1.2 Scheduler settings: Get’te oluşturulan entity persist edilmiyor

**Dosya:** `be-macro-git/.../GlobalSettingsService.java`  
**Satırlar:** 127–134 (`getSchedulerSettings`)

- `global.getSchedulerSettings()` null ise `new SchedulerSettings()` set edilip DTO dönülüyor; **repository.save(global) yok**.
- **Risk:** Bir sonraki `getGlobalSettings()` DB’den tekrar yüklendiğinde `schedulerSettings` yine null. Kullanıcı UI’da “varsayılan” görür, sonra PUT scheduler yapmadan GET’te tekrar boş/undefined görebilir. Ayrıca **GlobalSettingsSchedulerRunIntervalProvider** her seferinde DB’den okuyorsa yine null scheduler_settings görür, default 60’a düşer (çalışır ama tutarsız).
- **MVP etkisi:** Davranış kafa karıştırıcı olabilir; “kaydetmeden varsayılan göster” ile “kaynak hep DB” sözleşmesi çelişiyor.

**Öneri (ileride):** Ya get’te “lazy create” yapıp **save(global)** çağır (tek seferlik bootstrap), ya da get’te null ise sadece DTO’da default değerlerle dön, entity’ye yazma.

---

### 1.3 Reanalysis “due” mantığı: Interval kullanılmıyor olabilir

**Dosya:**  
- `be-macro-git/.../DevelopmentAnalysisJpaRepository.java` → `findReadyForReanalysis(Instant threshold)`  
- Runner: `AnalysisSchedulerRunner.runDueAnalyses()` → `provider.findReadyForReanalysis(now)` ile **Instant.now()** geçiriliyor.

- Sorgu: `lastReanalysisAt IS NOT NULL AND lastReanalysisAt <= :threshold`.  
- **reanalysis_interval_hours** (örn. 24) hiçbir yerde kullanılmıyor; threshold = “şu an”.
- **Risk:** Reanalysis bittikten sonra `lastReanalysisAt` güncelleniyorsa, bir sonraki runner tick’inde `lastReanalysisAt <= now` yine true olur → aynı analiz her runner çalışmasında yeniden reanalysis’e alınabilir (gereksiz yük, “reanalysis interval” davranışı yok).
- **MVP etkisi:** Reanalysis çok sık tetiklenebilir; kaynak ve DB yükü artar.

**Öneri (ileride):** Ya threshold’u “now minus effective reanalysis interval” yap (provider veya repository’de), ya da “due” hesabını “lastReanalysisAt + interval <= now” olacak şekilde repository/service tarafında yap.

---

### 1.4 Reset to defaults: Orphan kayıtlar ve çift row riski

**Dosya:** `be-macro-git/.../GlobalSettingsService.java`  
**Satırlar:** 98–122 (`resetToDefaults`)

- `createDefault()` ile yeni entity ağacı oluşturuluyor; sadece main entity’nin `id` (ve `createdAt`) eski row’a set ediliyor; alt entity’ler yeni instance.
- **CascadeType.ALL** ile save edilince yeni EfficiencySettings, PrSettings, SchedulerSettings vb. **yeni row** olarak insert edilir; eski child row’lar FK ile artık main’e bağlı olmaz (orphan).
- **Risk:** Her reset’te biriken orphan row’lar; ileride unique constraint veya “tek row” varsayımları bozulabilir.
- **MVP etkisi:** Kısa vadede çalışır; uzun vadede tablolar şişer, tekilleştirme (singleton) bozulabilir.

**Öneri (ileride):** Mevcut koddaki yorumla uyumlu: “Update current with default values” (mevcut entity ağacını field field güncelle) veya delete + insert (transaction içinde eski child’ları silip sonra default insert).

---

## 2. Bootstrap / ilk kurulum

- **V2:** `global_coding_analysis_settings` tek row insert.  
- **V8:** Tablo `global_analysis_settings` olarak rename.  
- **V18:** `global_analysis_settings`’ten veri alınıp `global_development_analysis_settings` + child tablolar dolduruluyor; **sadece `IF FOUND` (eski tabloda row varsa)**.
- **Risk:** V18’i “global_analysis_settings” hiç olmamış bir DB’de (örn. farklı migration path) çalıştırırsanız, **hiç row insert edilmez** → `getGlobalSettings()` “Global development settings not found” fırlatır.
- **Mevcut tipik path:** V2 → V8 → V18 ile tek row her zaman oluşuyor. Alternatif migration sıraları veya fresh schema’da V18’den başlama senaryosu varsa dokümante edilmeli veya V18’e “IF NOT FOUND THEN insert default row” eklenmeli (ileride).

---

## 3. Mimari / bakım darboğazları

| Konu | Açıklama | MVP için |
|------|----------|----------|
| **updateGlobalSettings tek serviste çok sorumluluk** | Onlarca alan tek metotta if/set; yeni alan = aynı yere dokunuş. | Kabul edilebilir; ileride command→entity mapper veya küçük “patch” metodları düşünülebilir. |
| **Scheduler interval kaynağı** | Runner interval = `SchedulerRunIntervalProvider` → git’te `DevelopmentSettingsUseCase.getGlobalSettings().getSchedulerSettings()`. Aynı kaynak GET/PUT scheduler ile aynı; dokümantasyonla net. | SCHEDULER_ENTITY_AND_DATA_FLOW.md ile yeterli. |
| **İki scheduled metod aynı lastRunMillis** | `runDueAnalyses` tek metot; sync + reanalysis aynı tick’te, tek interval. Race yok. | İyi. |
| **Deprecated kolonlar** | `scheduler_check_interval_minutes`, `reanalysis_check_interval_minutes` entity’de deprecated; DTO/API’da yok. Geriye dönük okuma (run_interval fallback) var. | Bakım maliyeti düşük; ileride migration ile kolon drop. |

---

## 4. Özet: Ne yapılmalı (öncelik)

1. **Yüksek:** `updateGlobalSettings` içinde PrSettings, ExclusionSettings, WorkScheduleSettings için null-safe kullanım (NPE’yi kaldır).
2. **Orta:** `getSchedulerSettings` davranışı netleştir: ya null ise persist et ya da sadece DTO default’u dön, “kaynak hep DB” ile tutarlı ol.
3. **Orta:** Reanalysis “due” koşulunda `reanalysis_interval` (veya effective interval) kullanılması; aksi halde reanalysis her tick’te tetiklenebilir.
4. **Düşük:** Reset to defaults’ta orphan row’lar; MVP’de ertelenebilir, ileride “update in place” veya kontrollü delete/insert.
5. **Düşük:** V18’de “global_analysis_settings yoksa” default row insert (eğer böyle bir kurulum path’i kullanılacaksa).

Bu liste “en iyi kod yazmadığım koddur” ve MVP odaklı; sadece çalışırlık ve regresyonu korumak için minimum müdahaleler önerilir.
