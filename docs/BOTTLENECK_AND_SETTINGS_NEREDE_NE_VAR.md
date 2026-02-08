# Nerede Ne Var? – Settings, Rules, Rule Set’leri

Bu dokümanda **Scheduler / Exclusion / Efficiency Settings** ile **atomic rule set’lerinin** nerede olduğu ve **rule’ları nerede tanımlayacağın** netleştiriliyor. Ayrıca **domain** konusu açıklanıyor.

---

## 1. “Macro settings” ve Development ayarları nerede?

**Ayrı bir “be-macro-settings” modülü yok.** Development tarafındaki global ayarların hepsi **be-macro-git** içinde.

- **Yol:** `be-macro-git/src/main/java/com/bemacro/git/domain/entity/`
  - **GlobalDevelopmentAnalysisSettings** – Tüm development ayarlarının toplandığı ana entity (global_development_analysis_settings tablosu).
  - **settings/** altında:
    - **EfficiencySettings** – efficiency_settings (churn threshold, multipliers vb.)
    - **ExclusionSettings** – exclusion_settings (merge commit, bot, file patterns)
    - **SchedulerSettings** – scheduler_settings (cron, interval)
    - **PrSettings** – PR eşikleri, süre hedefleri
    - **WorkScheduleSettings** – çalışma saatleri

Yani: **Scheduler Settings, Exclusion Settings, Efficiency Settings** hepsi **be-macro-git** modülünde, `domain/entity/settings/` ve `GlobalDevelopmentAnalysisSettings` altında. Başka modülde değiller.

---

## 2. Value object’ler (Severity, RuleType, Operator) nerede?

Şu an **iki yerde** tanımlı (duplikasyon var):

| Değer | be-macro-settings | be-macro-bottleneck-core |
|-------|-------------------|---------------------------|
| Severity | `com.bemacro.settings.domain.valueobject.Severity` | `com.bemacro.bottleneck.domain.valueobject.Severity` |
| RuleType | `com.bemacro.settings.domain.valueobject.RuleType` | `com.bemacro.bottleneck.domain.valueobject.RuleType` |
| Operator | `com.bemacro.settings.domain.valueobject.Operator` | `com.bemacro.bottleneck.domain.valueobject.Operator` |
| LogicOperator | `com.bemacro.settings.domain.valueobject.LogicOperator` | `com.bemacro.bottleneck.domain.valueobject.LogicOperator` |

- **Development (git)** şu an **be-macro-settings**’teki entity ve servisleri kullanıyor (AtomicRule, RuleEvaluationService).
- **be-macro-bottleneck-core** kendi value object’lerine sahip; ileride tek kaynak olarak core’u kullanırsan, settings’tekiler kaldırılabilir veya core’a referans verilir.

---

## 3. Atomic rule set’leri (TOO_MANY_FILES, HIGH_CHURN, vb.) nerede tanımlı?

Şu an **Java’da tek bir “rule set tanımı” yok.** Tüm kurallar **veritabanı migration** ile geliyor:

- **Tablo:** `be-macro-git/src/main/resources/db/migration/V13__create_settings_tables.sql`  
  - `atomic_rules` tablosu + ilk INSERT’ler.
- **Yeni kurallar:** `be-macro-git/src/main/resources/db/migration/V14__add_new_atomic_rules.sql`  
  - TOO_MANY_FILES, SELF_MERGE, NO_REVIEWER, HIGH_REWORK, REVIEWER_OVERLOAD, RUBBER_STAMP, SINGLE_REVIEWER, AFTER_HOURS, WEEKEND_WORK, CONTINUOUS_WORK, KNOWLEDGE_ISLAND, LOW_OWNERSHIP, FORMER_CONTRIBUTOR, POOR_COMMIT_MSG, FIXUP_COMMITS vb.

Yani **rule set’leri şu an sadece SQL INSERT’lerde.** Java tarafında “burada listeliyoruz” dediğin tek bir sınıf/enum yok; bu yüzden “rule set’leri nereye tanımladın?” sorusunun cevabı: **V13 ve V14 migration dosyaları.**

---

## 4. Rule set’leri nerede tanımlanmalı? (Tek yer, “tık tık”)

İki mantıklı seçenek:

**A) Java’da tek yer (önerilen)**  
- **be-macro-git** içinde, bottleneck-core’u kullanıyorsan:  
  - Bir sınıf veya enum (örn. `DevelopmentAtomicRules` veya `GitRuleDefinitionProvider`)  
  - Sadece `atomicRules()` ile liste döner; **domain parametresi olmaz.**  
- Bu liste hem “statik tanım” hem de sync ile DB’ye yazılır; UI/API hep aynı kurallarla çalışır.  
- Böylece “rule set’leri nerede?” → “Git modülünde, şu sınıf/enum.”

**B) Migration’ı kaynak kabul et**  
- Kural set’i SQL’de kalmaya devam eder; Java tarafında sadece DB’den okuyup kullanırsın.  
- “Nerede tanımlı?” cevabı: **V13 / V14 migration dosyaları.**

Domain’e gerek kalmaması için: **RuleDefinitionProvider’dan `domain()` tamamen kaldırılır.** Tek modül tek kural set’i kullanıyorsa zaten tek kaynak vardır; API’de ve provider’da domain geçmez, “tık tık” kullanırsın.

---

## 5. Domain neden gereksin? (RuleDefinitionProvider)

Senin beklentin: **Domain bilgisi olmadan**, sadece “bu modülün kuralları” diye tık tık kullanmak.

- **Neden konulmuştu?** Aynı uygulamada birden fazla “domain” (GIT, SPECIFICATION) aynı tabloda tutulsun diye; sync sırasında hangi kuralın hangi modüle ait olduğu bilinsin diye.
- **Senin kullanımın:** Her modül kendi DB’sini / kendi kurallarını kullanıyor; başka modüle referans yok. O yüzden **domain’e ihtiyaç yok.**
- **Yapılması gereken:**  
  - **RuleDefinitionProvider**’dan `domain()` kaldırılır.  
  - Provider sadece `atomicRules()` (ve isteğe bağlı `compositeRules()`) döner.  
  - Sync, “bu uygulamada kayıtlı tek provider’ın kuralları” olarak çalışır; domain sütunu kullanılmaz veya sabit/default bir değer yazılır.

Böylece “domain geçmeden tık tık” davranışı sağlanır.

---

## 6. Kısa özet tablo

| Ne | Nerede |
|----|--------|
| SchedulerSettings, ExclusionSettings, EfficiencySettings | **be-macro-git** → `domain/entity/settings/` + `GlobalDevelopmentAnalysisSettings` |
| Atomic rule set’leri (mevcut) | **be-macro-git** → `db/migration/V13`, `V14` (SQL INSERT) |
| Rule set’leri tek yer (öneri) | **be-macro-git** → bir sınıf/enum (örn. `DevelopmentAtomicRules` veya `GitRuleDefinitionProvider`) – sadece `atomicRules()` |
| Severity, RuleType, Operator | Hem **be-macro-settings** hem **be-macro-bottleneck-core** (şu an duplikasyon) |
| Domain (RuleDefinitionProvider) | Kaldırılmalı; böylece domain olmadan “tık tık” kullanılır |

İstersen bir sonraki adımda: (1) RuleDefinitionProvider’dan `domain()` kaldırılması ve (2) be-macro-git içinde rule set’lerinin tek bir Java sınıfında/enumda toplanması için somut patch’leri çıkarabilirim.
