# Bottleneck Mimarisi: Core vs Git, PR vs Commit

Bu dokümanda bottleneck’lerin **hedeflenen** modeli (detect once → persist → query), mevcut açık ve uygulama planı özetlenir.

---

## 1. Hedef model (beklenen davranış)

- **Rule’lar ve override’lar** (bottleneck-core): Hangi kurallar var, eşikler ne, analiz bazlı override’lar. Bunlar zaten var; detection bu kurallara göre çalışır.
- **Detection** belirli bir **tetikleyicide** çalışır (PR sync sonrası, zamanlanmış job, veya ilk istekte bir kez “lazy”). Her seferinde tüm tarih aralığını tekrar tekrar hesaplamak **yok**.
- **Sonuçlar kalıcı kaydedilir**: Root cause’lar, hangi commit/PR’da hangi bottleneck tespit edildi. Böylece aynı model korunur, iş yükü tekrarlanmaz.
- **API (GET .../metrics/bottlenecks)** sadece **kayıttan okur**. Gerekirse “bu aralık için hiç detection çalışmamış” ise bir kez çalıştırıp kaydedip dönebilir (lazy run once); sonrasında hep storage’dan okunur.

Yani: **Detect once, persist, query from storage.** Rule override / global rule’lar “ne ölçeceğimizi” belirler; detection bu kurallarla bir seviyede çalışır, çıktıyı yazar; sonrasında tekrar hesaplama yok.

---

## 2. Mevcut durum ve açık

| Tür | Tetikleyici | Persist | API davranışı | Durum |
|-----|-------------|--------|----------------|-------|
| **PR bottleneck** | PR sync sonrası (her PR için `calculatePrBottlenecks`) | ✅ `PrBottleneck`, `pr_bottlenecks` | `GET .../metrics/pr/bottlenecks` kayıttan okuyor | ✅ Doğru model |
| **Commit bottleneck** | **Yok** (sadece API’den tetikleniyor) | ❌ **Kayıt yok** | Her `GET .../metrics/bottlenecks` **tüm detection’ı yeniden** çalıştırıyor | ❌ Açık |

Commit bottleneck tarafı şu an “anlık hesaplama” yapıyor; büyük veride iş yükü artar ve model beklentisiyle uyumsuz. Rule’ları override edip “bu analizde şu kurallarla tespit et” dediğimizde, bu tespitin **bir kez** yapılıp **kaydedilmesi** ve sonrasında **sadece okunması** gerekir.

---

## 3. be-macro-bottleneck-core’un rolü (kütüphane; scope yok)

- **Kütüphane**: Core **veri saklamaz**; sadece tip/şema ve kural mantığı sağlar.
- **Kural tanımları**: Atomic/composite rule’lar, eşikler, domain. Override / seçim (RuleOverrideController, RuleSelectionController).
- **Tipler**: `RootCause`, `BottleneckResult` (value object) — detection sonucunun şeması. Persistence **core’da yok**; her modül bu tipleri kullanıp **kendi DB’sinde** kendi tablosuna yazar.
- **Port (opsiyonel)**: `BottleneckRepository` — implementasyon **modülde**; modül kendi tablosuna yazar. Core scope bilmez; “ilgili analiz” modülün kendi context’i (örn. development_analysis_id).

Yani: Core = kurallar + RootCause/BottleneckResult tipleri. **Kaydetme tamamen modül tarafında**, modülün kendi şemasında ve kendi entity’si ile. Modül kendi DB’sine gittiğinde ilgili bottleneck’ler ve root cause’lar zaten orada (scope parametresi yok).

---

## 4. Neden PR/commit listesi API’si bottleneck-core’da değil?

- Veri (analysis, PR, commit) **git** modülünde. “Bu analizde hangi bottleneck’ler var?” sorusu bu veri + **kaydedilmiş detection sonuçları** ile yanıtlanır.
- Core’un presentation’ı **kural yönetimi** (rules CRUD, overrides, selections). Listeleme API’si veriyi ve detection sonuçlarını bilen yerde (git) kalır.

---

## 5. Hedef tasarım: Commit bottleneck’leri persist — modül kendi DB'si (scope yok)

### 5.1 Ne kaydedilecek, nerede?

- **Commit (ve rule-based) bottleneck sonuçları** git modülünde, **git'in kendi DB'sinde** (scope kolonu yok; "ilgili" = development_analysis_id). **Root cause** core'daki `RootCause` tipine uygun (embed/JSON) bu tabloda; core'da ayrı tablo yok. Öneri (git): `bottleneck_detection_results` — development_analysis_id, rule_code, severity, root_cause, subject_type, subject_id, detected_at, date_range, payload. Specification ileride kendi DB'sinde kendi tablosu (aynı core tipleri).

### 5.2 Detection ne zaman çalışacak?

- **A) PR sync sonrası (analiz bazlı)**: Bir analiz için PR sync bittiğinde, o analizin “son 30 gün” (veya son sync aralığı) için commit bottleneck detection bir kez çalışır, sonuçlar yazılır.
- **B) Zamanlanmış job**: Örn. günlük; her analiz için “son 1 gün” veya “son run’dan bugüne” için detection çalışır, sonuçlar güncellenir.
- **C) Lazy (ilk istek)**: `GET .../metrics/bottlenecks?startDate=&endDate=` için o (analysisId, startDate, endDate) için kayıt yoksa **bir kez** detection çalıştırılır, sonuç persist edilir, response döner. Sonraki isteklerde aynı aralık için sadece DB’den okunur.

C, kullanıcı deneyimi için mantıklı (ilk açılışta bir kez hesaplanır, sonra hep hızlı). A veya B ile de “arka planda” periyodik güncelleme yapılabilir.

### 5.3 API davranışı (hedef)

- `GET .../metrics/bottlenecks?startDate=&endDate=`:
  1. İlgili (analysisId, startDate, endDate) için **kayıtlı** commit bottleneck sonuçları (ve varsa PR bottleneck özeti) okunur.
  2. **Varsa** → Bu kayıtlardan `BottleneckResponse` (summary, prBottlenecks, commitBottlenecks, okStatuses) oluşturulup döner. **Yeniden hesaplama yok.**
  3. **Yoksa** (opsiyonel):
     - Lazy: Detection bir kez çalıştırılır, sonuçlar persist edilir, aynı response döner.
     - Lazy yoksa: Boş veya 404 benzeri “henüz bu aralık için detection çalışmadı” denebilir.

Böylece rule override’lar ve genel rule’lar “ne tespit edeceğimizi” belirler; detection belirli bir seviyede (sync / schedule / lazy) çalışır ve **model korunur**, tekrar tekrar ağır hesaplama yapılmaz.

---

## 6. Uygulama planı (kısa)

1. **Persistence modeli (git — kendi DB'si)**  
   - Git'in kendi şemasında tablo (örn. `bottleneck_detection_results`): development_analysis_id, rule_code, severity, root_cause (core RootCause tipine uygun), subject_type, subject_id, detected_at, date_range, payload. Entity + repo + migration git modülünde; core'da tablo yok.

2. **Detection’ı “run ve persist” hâline getirmek**  
   - `BottleneckDetectionService.detectBottlenecks()` mevcut haliyle “hesapla, dön” yapıyor.  
   - Yeni bir use case / metot: `runDetectionAndPersist(analysisId, startDate, endDate)`:  
     - Mevcut `detectBottlenecks` mantığını kullan (veya ortak bir “detect” içinden çağır).  
     - Dönen `commitBottlenecks` (ve gerekirse PR tarafı) için yeni entity’lere map edip kaydet.  
   - Tetikleyici:  
     - PR sync sonunda (analiz bazlı) bu metodu çağır **ve/veya**  
     - Scheduler’dan periyodik **ve/veya**  
     - GET handler’da “kayıt yoksa bir kez çalıştır” (lazy).

3. **GET .../metrics/bottlenecks’i “okuma” yapmak**  
   - Yeni servis: `getBottlenecksFromStorage(analysisId, startDate, endDate)`:  
     - İlgili `BottleneckDetectionRun` / `CommitBottleneckRecord` kayıtlarını oku.  
     - Bunlardan `BottleneckResponse` (summary, prBottlenecks, commitBottlenecks, okStatuses) üret.  
   - MetricsController:  
     - Önce `getBottlenecksFromStorage` çağır.  
     - Kayıt varsa bu response’u dön.  
     - Kayıt yoksa (lazy ise) `runDetectionAndPersist` çağır, sonra aynı response’u dön; lazy yoksa boş/uygun mesaj.

4. **BottleneckRepository (core)**  
   - Core’da port (sözleşme) kalır; **implementasyon git’te** (veya her modülde): modül kendi tablosuna yazar. Core’da merkezi tablo ve scope yok; modül kendi DB’sine gidince ilgili bottleneck’ler ve root cause’lar kendi tablosundan okunur.

Bu adımlarla: Rule’ları override ettiğin, detection’ın belli bir seviyede çalıştığı, root cause’ların kaydedildiği ve tekrar tekrar hesaplama yükünden kurtulduğun bir model elde edilir.

---

## 7. Özet tablo (hedef)

| Soru | Cevap |
|------|--------|
| Rule’lar / override’lar nerede? | **bottleneck-core** (kütüphane; zaten var). |
| RootCause / sonuç şeması nerede? | **bottleneck-core** (tip/ value object); persistence core’da **yok**. |
| Sonuçlar nerede saklanır? | **Her modül kendi DB’sinde**: Git → git şemasında kendi tablosu (development_analysis_id). Scope yok; modül kendi tablosuna gidince ilgili bottleneck + root cause orada. |
| Detection ne zaman çalışır? | Tetikleyicide: PR sync sonrası ve/veya scheduler ve/veya ilk istekte bir kez (lazy). |
| GET .../metrics/bottlenecks ne yapar? | **Modülün kendi** tablosundan okur (analysis_id + tarih); gerekirse (lazy) kayıt yoksa bir kez detection çalıştırıp kendi tablosuna kaydeder. |
| Neden scope yok? | Veri zaten modülün kendi DB’sinde; “ilgili” = modülün kendi analysis_id’si. Core sadece kütüphane (tipler + kurallar). |

---

## 8. Standart format ve hazır akış (plan uygulandı)

- **Format**: Core'da `BottleneckResultDto` (contextId, ruleCode, severity, rootCauseMessage, subjectType, subjectId, affectedCount, payload, detectedAt, dateRangeStart, dateRangeEnd). Modül entity'yi bu formata uygun oluşturur; sıfırdan icat yok.
- **Port'lar**: `BottleneckResultPersistencePort` (save, findByContextAndDateRange, deleteByContextAndDateRange), `BottleneckEvaluationPort` (evaluate). Implementasyon modülde (git: BottleneckResultPersistencePortAdapter, BottleneckEvaluationPortAdapter).
- **Hazır akış**: Controller (core: POST/GET /api/v1/bottleneck/detection/run|results), orkestrasyon (`BottleneckDetectionOrchestrationService.runDetection`). Tetikleme: sync sonrası ve reanalysis'ta runDetection çağrılır; GET /metrics/bottlenecks önce core getResults, yoksa runDetection sonra getResults.

## 9. Domain: Entity’de yok, yönlendirme URL/modül ile

- **Karar**: Rule’lar hangi modülde (git, specification) çalışıyorsa o modülün DB’sinde tutulur. Aynı modül içinde “Development” vs “Specification” diye ayrı scope tutmuyoruz; **modül sınırı = yönlendirme**. Bu yüzden **entity seviyesinde `domain` alanına gerek yok**.
- **Pratik sonuç**: `AtomicRule` ve `CompositeRule` entity’lerinde `domain` alanı kaldırıldı. Liste API’sinde `domain` query param yok; create request’te `domain` yok. UI hangi modülün ayarlarına girdiyse (Development Bottleneck Rules vs Specification) o modülün API’sine istek atar; veri zaten o modülün persistence’ında ayrışmış olur.
- **DB**: Mevcut `domain` sütunu migration ile kaldırılabilir (veya nullable bırakılıp kullanılmaz).

---

## 10. Dosya konumları (referans)

- **Kural / override API**: `be-macro-bottleneck-core/.../presentation/controller/` (RuleController, RuleOverrideController, RuleSelectionController).
- **Detection mantığı**: `be-macro-git/.../BottleneckDetectionService`.
- **PR bottleneck persist**: `PrBottleneck`, `PrBottleneckAggregationService`, PR sync sonrası çağrı.
- **Commit/rule bottleneck persist**: Formata uygun entity + port adapter'ları (BottleneckResultPersistencePortAdapter, BottleneckEvaluationPortAdapter). Core orkestrasyon + tetikleme sync/reanalysis. Eski: Yeni entity/repo + `runDetectionAndPersist` + tetikleyici(ler) + GET’in storage’dan okuması.
