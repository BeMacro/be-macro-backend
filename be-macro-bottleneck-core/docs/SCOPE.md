# be-macro-bottleneck-core — Business Spec

> Son güncelleme: 2026-03-05

---

## 1. Modül Kimliği

| Alan | Değer |
|------|-------|
| **Ne yapar** | Bottleneck tespit engine'i + widget framework'ü — rule evaluation, detection orchestration ve 5 hazır widget sağlar |
| **Kimin için** | Modüller (git, specification) bu framework'ü port'lar aracılığıyla implement eder |
| **Olmazsa ne olur** | Bottleneck tespiti yapılamaz, rule yönetimi olmaz, health score / severity dashboard'u çalışmaz |

---

## 2. Sorumluluklar

- Rule evaluation engine (`RuleEvaluationService`) — atomic ve composite kuralları metric değerlerine karşı değerlendirir
- Generic detection orchestration (`GenericBottleneckDetectionEngine`) — modül port'larını çağırıp sonuçları standart formata dönüştürür
- Rule CRUD yönetimi (`RuleManagementService`) — atomic/composite rule, selection, override işlemleri
- Rule definition sync (`RuleDefinitionSyncService`) — modül rule tanımlarını DB'ye senkronize eder
- Bottleneck definition aggregation (`BottleneckDefinitionService`) — tüm modüllerden type definition toplar
- Result persistence orchestration (`BottleneckDetectionOrchestrationService`) — detection trigger → persist akışı
- 5 widget provider: Health Score (scorecard), Severity Summary (scorecard group), Bottleneck List (table), Bottleneck Detail (card list), Affected Items (table)
- `AbstractBottleneckWidgetProvider` base class — bottleneck widget'ları için ortak altyapı
- `BottleneckMathCalculator` — health score hesaplama, severity aggregation, period comparison
- REST endpoint'leri — widget, definition, detection, rule CRUD controller'ları
- Core tablolar: `atomic_rules`, `composite_rules`, `rule_selections`, `rule_overrides`

## 3. Sorumluluk DIŞI

- Modül-specifik bottleneck kuralları burada **yaşamaz** (git kuralları → `be-macro-git`, specification kuralları → `be-macro-specification`)
- Modül-specifik metric hesaplama burada **yapılmaz** — `BottleneckMetricPort` üzerinden modüle delege edilir
- Modül-specifik data access burada **yoktur** — `BottleneckWidgetDataPort` üzerinden modüle delege edilir
- Widget framework tanımı burada **yapılmaz** (o `be-macro-widget`'ın sorumluluğu)
- Detection result tabloları burada **yoktur** — implement eden modülde (git, specification)
- İstatistik hesaplama burada **yapılmaz** — `be-macro-statistics` kullanılır

---

## 4. Bağımlılıklar

### Bu modül şunlara bağımlı:
| Modül | Neden |
|-------|-------|
| `be-macro-widget` | BaseWidgetProvider, WidgetData tipleri, VisualizationType, TrendDirection |
| `be-macro-statistics` | StatisticsCalculator (BottleneckMathCalculator tarafından kullanılır) |
| `be-macro-exception` | Assert, ErrorCode, BeMacroException hiyerarşisi |
| `be-macro-common` | ApiResponse, PageResponse |

### Bu modüle bağımlı olan:
| Modül | Neden |
|-------|-------|
| `be-macro-git` | BottleneckMetricPort, BottleneckWidgetDataPort, BottleneckDefinitionProvider implement eder |
| `be-macro-specification` | Aynı port'ları implement eder (planlanan) |
| `be-macro-server` | Runtime dependency |

---

## 5. Temel Sözleşmeler (Contracts)

### Input Port'lar (modüller implement eder):
| Port | Amaç |
|------|-------|
| `BottleneckMetricPort` | Modül metric evaluation sağlar: `evaluateRule()`, `getAffectedItems()`, `getSupportedRuleCodes()` |
| `BottleneckEvaluationPort` | Modül detection orchestration sağlar |
| `BottleneckDefinitionProvider` | Modül bottleneck type tanımlarını sağlar |
| `RuleDefinitionProvider` | Modül rule tanımları sağlar (atomicRules, compositeRules) |
| `CreatedByProvider` | Audit için createdBy bilgisi |

### Output Port'lar (infrastructure implement eder):
| Port | Amaç |
|------|-------|
| `BottleneckWidgetDataPort` | Widget provider'lar modül verilerine erişir |
| `BottleneckRepository` | Bottleneck result persistence |
| `BottleneckResultPersistencePort` | Result save/delete/find |
| `AtomicRuleRepository`, `CompositeRuleRepository` | Rule CRUD |
| `RuleSelectionRepository`, `RuleOverrideRepository` | Selection/override CRUD |

### Widget Type'lar:
| Widget | Visualization | Açıklama |
|--------|--------------|----------|
| `BOTTLENECK_HEALTH_SCORE` | SCORECARD | OK types / total → yüzde |
| `BOTTLENECK_SEVERITY_SUMMARY` | SCORECARD_GROUP | Severity bazlı count + trend |
| `BOTTLENECK_LIST` | TABLE | Tüm bottleneck'ler tablo halinde |
| `BOTTLENECK_DETAIL` | CARD_LIST | Tek bottleneck detayı: formula + root cause |
| `BOTTLENECK_AFFECTED_ITEMS` | TABLE | Etkilenen PR/commit'ler |

### Core DTO'lar:
| DTO | Amaç |
|-----|-------|
| `BottleneckResultDto` | Standart detection result formatı |
| `RuleEvaluationResult` | Modül adapter evaluation sonucu (metricValue, bottleneckDetected, rootCauseMessage) |
| `ScopeRuleEvaluationResult` | Scope-based rule evaluation sonucu (ruleId, severity, violated, actualValue) |
| `AtomicRuleWithSelection` | Rule + selection çifti, effective threshold hesaplama |

---

## 6. Karar Haritası

| Senaryo | Bu modül mü? | Neden |
|---------|-------------|-------|
| Yeni bottleneck kuralı ekleme (ör: "Stale PR") | Hayır | Kural tanımı git modülünde, RuleDefinitionProvider üzerinden |
| Rule threshold güncelleme | Evet | RuleManagementService sorumlu |
| Health score widget'ı düzeltme | Evet | HealthScoreWidgetProvider burada |
| Git-specific metric hesaplama | Hayır | BottleneckMetricPort implementasyonu git modülünde |
| Yeni widget tipi ekleme (ör: trend chart) | Evet | Widget provider buraya eklenir |
| Detection result tablolarının şeması | Hayır | İlgili modülün migration'ında |
| Composite rule CRUD | Evet | RuleManagementService sorumlu |

---

## 7. Tablo Sahipliği

| Tablo | Sahip | Açıklama |
|-------|-------|----------|
| `atomic_rules` | bottleneck-core | Tüm atomic rule tanımları |
| `composite_rules` | bottleneck-core | Composite rule tanımları |
| `rule_selections` | bottleneck-core | Scope bazlı rule enable/disable |
| `rule_overrides` | bottleneck-core | Analysis bazlı threshold override |
| `bottleneck_detection_results` | İlgili modül | Detection sonuçları modülde saklanır |

## 8. Framework Felsefesi

Bu modül **ENGINE + FRAMEWORK** yaklaşımı izler:
- Modüller port'ları implement eder → 5 widget + rule engine + detection otomatik gelir
- Modülün yapması gereken minimum: `BottleneckMetricPort`, `BottleneckWidgetDataPort`, `RuleDefinitionProvider` implement etmek
- Core hiçbir zaman modül-specifik bilgi içermez — her şey port abstraction'ı üzerinden akar
