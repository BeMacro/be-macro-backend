# Development Analysis – Test Senaryoları (Test Cases)

Bu doküman, **be-macro-git** Development Analysis özelliğinin uçtan uca test senaryolarını tanımlar. Kapsam: analiz oluşturma (tek/çoklu modlar), global ayarlar, effective settings birleşimi, commit/PR verisi, Git work type metrikleri, bottleneck kuralları ve ilgili tüm API uç noktaları.

---

## 1. Genel Ayarlar (Global Settings)

**Base path:** `GET/PUT/POST /api/v1/settings/global-development`

### 1.1 Global ayarları getirme

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| G-01 | İlk kez global ayar yokken GET | `GET /api/v1/settings/global-development` | 200 + varsayılan değerler (efficiency, exclusion, PR, scheduler, work schedule, override izinleri) veya bootstrap ile oluşturulmuş tek kayıt |
| G-02 | Global ayarlar mevcutken GET | Önce PUT ile güncelle, sonra GET | 200 + güncellenmiş efficiency/exclusion/scheduler/bottleneckRulesOverrideAllowed vb. |
| G-03 | Response yapısı | GET sonrası body | efficiencySettings, prSettings, exclusionSettings, schedulerSettings, workScheduleSettings, maxCommitsPerRun, batchSize, churnThresholdOverrideAllowed, workTypeMultipliersOverrideAllowed, fileExclusionsOverrideAllowed, bottleneckRulesOverrideAllowed vb. alanlar mevcut |

### 1.2 Global ayarları güncelleme (PUT)

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| G-04 | Kısmi güncelleme (sadece efficiency) | PUT body'de sadece efficiency alanları (churnThresholdDays, newWorkMultiplier, refactorMultiplier, churnMultiplier, helpOthersMultiplier, additionMultiplier, deletionMultiplier) | 200, diğer bölümler (exclusion, PR, scheduler) değişmeden kalır |
| G-05 | Kısmi güncelleme (sadece exclusion) | PUT body'de sadece exclusion alanları (excludedExtensions, excludedPaths, maxFileSizeKb, maxLinesPerFile, excludeMergeCommits, excludeBotCommits, botPatterns) | 200, efficiency/PR/scheduler değişmez |
| G-06 | Kısmi güncelleme (sadece PR ayarları) | PUT body'de sadece PR alanları (smallPrLines, mediumPrMaxLines, largePrLines, firstReviewTargetHours, mergeTimeTargetHours, includeDraftPrs, includeClosedPrs) | 200, diğer bölümler korunur |
| G-07 | Override izinlerini kapatma | PUT ile bottleneckRulesOverrideAllowed: false | 200; sonra analiz oluştururken/güncellerken bottleneckOverrides gönderilse bile override uygulanmaz |
| G-08 | Override izinlerini açma | PUT ile churnThresholdOverrideAllowed, workTypeMultipliersOverrideAllowed, fileExclusionsOverrideAllowed vb. true | 200, yeni analizlerde ilgili override’lar uygulanabilir |
| G-09 | X-User-Id header (opsiyonel) | PUT ile X-User-Id: "user-123" | 200, audit için kullanılıyorsa kaydedilir |
| G-10 | Geçersiz body (validasyon) | PUT ile negatif churnThresholdDays veya geçersiz tip | 400 Bad Request |

### 1.3 Global ayarları sıfırlama (reset)

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| G-11 | Reset to defaults | `POST /api/v1/settings/global-development/reset` | 200 + factory default değerler (efficiency, exclusion, PR, scheduler, override izinleri) |
| G-12 | Reset sonrası GET | Reset → GET | 200 + sıfırlanmış değerler |

---

## 2. Development Analysis – CRUD ve Listeleme

**Base path:** `GET/POST/PUT/DELETE /api/v1/development-analyses`

### 2.1 Liste ve filtreleme

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| DA-01 | Tüm analizleri listele | `GET /api/v1/development-analyses` | 200 + analiz listesi (boş array veya dolu) |
| DA-02 | ID ile getir | Geçerli analysis UUID ile `GET /api/v1/development-analyses/{id}` | 200 + tek analiz (id, name, datasourceId, status, platform, selectionMode, repositoryFullName, settings, exclusionConfig, schedulerConfig vb.) |
| DA-03 | Geçersiz ID | `GET /api/v1/development-analyses/{geçersiz-uuid}` | 404 veya 400 (implementation’a göre) |
| DA-04 | Status ile filtrele | `GET /api/v1/development-analyses/status/PENDING` (IDLE, RUNNING, FINISHED, FAILED, PAUSED) | 200 + sadece o statüdeki analizler |
| DA-05 | Geçersiz status | `GET /api/v1/development-analyses/status/INVALID` | 400/500 (valueOf hatası) |
| DA-06 | Datasource ile filtrele | `GET /api/v1/development-analyses/datasource/{datasourceId}` | 200 + sadece o datasource’a ait analizler |

### 2.2 Analiz oluşturma – Tek repo (SINGLE_REPO)

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| DA-07 | Minimal tek repo analizi | POST body: datasourceId, name, platform, selectionMode: "single_repo" (veya filter_by + filterMode: "url"/"org_repo"), repositoryFullName, repositoryUrl; diğer alanlar null/boş | 200 + BatchAnalysisCreationResult (single) içinde 1 analiz, status PENDING |
| DA-08 | Tek repo + settings override | Aynı + settings (churnThresholdDays, newWorkMultiplier, …), exclusionConfig, schedulerConfig | 200, analiz bu override’larla kaydedilir; effective settings’te global ile merge edilir |
| DA-09 | Tek repo + bottleneck overrides | Aynı + bottleneckOverrides: [{ ruleCode: "HIGH_CHURN", enabled: true, threshold: 50 }]; global’da bottleneckRulesOverrideAllowed: true | 200, analiz oluşur; GET effective-settings veya bottleneck hesaplamasında bu override kullanılır |
| DA-10 | Tek repo + bottleneck overrides ama global’da kapalı | bottleneckRulesOverrideAllowed: false iken bottleneckOverrides gönder | 200, analiz oluşur; override’lar uygulanmaz (log’da ignore uyarısı) |
| DA-11 | defaultBranch verilmezse | defaultBranch: null/boş | "main" varsayılan olarak atanır |
| DA-12 | Geçersiz datasourceId | Var olmayan datasourceId | 404/400 (token veya repo listesi alınamazsa) |

### 2.3 Analiz oluşturma – Tüm erişilebilir repolar (ALL_ACCESSIBLE)

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| DA-13 | Combined – tek analiz kartı | selectionMode: "all_accessible", analysisMode: "combined", name, datasourceId, platform | 200 + BatchAnalysisCreationResult (single), 1 analiz; tüm repolar bu analiz altında toplanır |
| DA-14 | Separate – repoya göre | selectionMode: "all_accessible", analysisMode: "separate", separateBy: "repositories" | 200 + BatchAnalysisCreationResult (batch), N analiz (her repo için bir); separateBy: "REPOSITORIES" |
| DA-15 | Separate – organizasyona göre | selectionMode: "all_accessible", analysisMode: "separate", separateBy: "organizations" | 200 + BatchAnalysisCreationResult (batch), org sayısı kadar analiz; her analiz o org’daki tüm repoları kapsar |
| DA-16 | Erişilebilir repo yok | Token ile hiç repo dönmez | 200 + 0 veya 1 boş analiz; hata değil, boş liste davranışı net olmalı |

### 2.4 Analiz oluşturma – Organizasyon filtresi (FILTER_BY_ORG)

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| DA-17 | Org altındaki tüm repolar – combined | selectionMode: "filter_by", filterMode: "org_all", organization: "{orgId}", analysisMode: "combined" | 200 + 1 analiz; o org’daki tüm repolar tek analizde |
| DA-18 | Org altındaki tüm repolar – separate by repos | selectionMode: "filter_by", filterMode: "org_all", organization: "{orgId}", analysisMode: "separate", separateBy: "repositories" | 200 + N analiz (org’daki repo sayısı) |
| DA-19 | Org altındaki tüm repolar – separate by orgs | Aynı + separateBy: "organizations" | Tek org olduğu için 1 analiz (org sayısı 1) |
| DA-20 | Var olmayan org | organization: "olmayan-org-id" | 200 + 0 analiz veya hata; davranış dokümante |

### 2.5 Legacy endpoint – single

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| DA-21 | POST /single – analysisMode yok sayılır | POST /development-analyses/single, body’de analysisMode: "separate" | 200 + tek DevelopmentAnalysisDto; her zaman tek analiz oluşur |

### 2.6 Analiz güncelleme (PUT)

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| DA-22 | İsim/açıklama güncelleme | PUT /{id} body: name, description | 200 + güncellenmiş analiz |
| DA-23 | settings / exclusionConfig / schedulerConfig güncelleme | PUT body: settings, exclusionConfig, schedulerConfig | 200; effective settings sonraki hesaplamalarda yeni değerleri kullanır |
| DA-24 | bottleneckOverrides güncelleme | PUT body: bottleneckOverrides (global izin açıksa) | 200; mevcut override’lar silinir, yenileri yazılır |
| DA-25 | Olmayan analiz | PUT /{var-olmayan-id} | 404/400 |
| DA-26 | Kısmi body (sadece name) | PUT body: { "name": "Yeni Ad" } | 200, sadece name güncellenir; diğer alanlar korunur |

### 2.7 Analiz silme (DELETE)

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| DA-27 | Geçerli analiz silme | DELETE /api/v1/development-analyses/{id} | 204 No Content; ilgili commit, PR, excluded commit, rule config kayıtları cascade/silme kurallarına göre temizlenir |
| DA-28 | Olmayan analiz silme | DELETE /var-olmayan-id | 404/400 |
| DA-29 | Silinen analiz için GET | Silinen id ile GET /{id} | 404 |

---

## 3. Effective Settings (Birleştirilmiş Ayarlar)

**Endpoint:** `GET /api/v1/development-analyses/{id}/effective-settings`

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| ES-01 | Override yok – sadece global | Analiz oluştur (settings/exclusionConfig/scheduler null); GET effective-settings | 200 + tüm değerler global ile aynı (churnThresholdDays, multipliers, PR thresholds, exclusions, scheduler) |
| ES-02 | Analiz seviyesinde settings override | Analizde settings.churnThresholdDays: 14, global: 7 | 200 + churnThresholdDays: 14 |
| ES-03 | Analiz seviyesinde exclusion override | Analizde exclusionConfig.excludedExtensions: ".min.js"; global farklı | 200 + excludedExtensions: ".min.js" |
| ES-04 | Analiz seviyesinde scheduler override | Analizde schedulerConfig.schedulerEnabled: false | 200 + schedulerEnabled: false |
| ES-05 | Kısmi override – sadece bir multiplier | Analizde sadece newWorkMultiplier: 2.0; diğerleri null | 200 + newWorkMultiplier: 2.0; diğer multiplier’lar global’dan |
| ES-06 | Olmayan analiz | GET effective-settings olmayan id | 404/400 |

---

## 4. Analiz Yaşam Döngüsü ve Tetikleyiciler

**Status akışı:** PENDING → (sync tetiklenir) → RUNNING → IDLE / FINISHED / FAILED; PAUSED (pause ile); resume ile IDLE’a dönülebilir.

### 4.1 Sync tetikleme

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| LC-01 | İlk sync (PENDING analiz) | POST /api/v1/development-analyses/{id}/sync | 200 + TriggerResult (triggered: true vb.); status RUNNING’e geçer; commit/PR toplama başlar |
| LC-02 | Zaten RUNNING analizde sync | Status RUNNING iken POST /sync | 200 veya 409/400 “already running” (implementation’a göre) |
| LC-03 | PAUSED analizde sync | Önce pause, sonra POST /sync | Davranış netleştirilmeli: sync kabul edilir mi, status RUNNING olur mu |
| LC-04 | Olmayan analiz sync | POST /sync var olmayan id | 404/400 |

### 4.2 Reanalyze tetikleme

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| LC-05 | Reanalyze (mevcut commit/PR verisiyle yeniden hesaplama) | POST /api/v1/development-analyses/{id}/reanalyze | 200 + TriggerResult; metrik/bottleneck yeniden hesaplanır |
| LC-06 | RUNNING iken reanalyze | Status RUNNING iken POST /reanalyze | 200 veya “already running” (implementation’a göre) |
| LC-07 | Henüz sync olmamış analizde reanalyze | Hiç sync yapılmamış PENDING analiz | 200; veri yoksa boş sonuç veya anlamlı mesaj |

### 4.3 Pause / Resume

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| LC-08 | Pause | POST /api/v1/development-analyses/{id}/pause | 200 + analiz; status PAUSED |
| LC-09 | Zaten PAUSED’da pause | Tekrar POST /pause | 200, status PAUSED kalır |
| LC-10 | Resume | POST /api/v1/development-analyses/{id}/resume | 200 + analiz; status IDLE (veya PENDING) |
| LC-11 | RUNNING iken pause | Sync devam ederken pause | 200; scheduler durur, mevcut run tamamlanabilir veya iptal (implementation’a göre) |

---

## 5. Excluded Commits (Hariç Tutulan Commit’ler)

**Base path:** `GET/POST/DELETE /api/v1/development-analyses/{id}/excluded-commits`

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| EX-01 | Liste boş | Yeni analiz, GET excluded-commits | 200 + [] |
| EX-02 | Commit hariç tut | POST body: { "commitSha": "abc123...", "reason": "Merge test" } | 200 + ExcludedCommitDto |
| EX-03 | Aynı commit tekrar exclude | Aynı commitSha ile tekrar POST | 200 (idempotent) veya 409 (zaten var) |
| EX-04 | Liste ile doğrulama | POST sonrası GET excluded-commits | 200 + en az bir kayıt, commitSha ve reason eşleşir |
| EX-05 | Commit’i tekrar dahil etme | DELETE /excluded-commits/{commitSha} | 204; sonra GET’te bu sha listede olmamalı |
| EX-06 | Olmayan commitSha ile DELETE | DELETE /excluded-commits/olmayan-sha | 204 veya 404 (implementation’a göre) |
| EX-07 | Commit metriklerden çıkar | Bir commit exclude edildikten sonra sync/reanalyze; commit listesi ve work type metrikleri bu commit’i içermemeli | Commit sayısı ve work type dağılımı bu commit olmadan hesaplanır |

---

## 6. Ham Veri API’leri (Commits & Pull Requests)

**Endpoints:**  
- `GET /api/v1/development-analyses/{id}/commits`  
- `GET /api/v1/development-analyses/{id}/pull-requests`

### 6.1 Commits

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| CD-01 | Sync öncesi boş | Yeni analiz, sync yapılmadan GET /commits | 200 + [] |
| CD-02 | Sync sonrası commit listesi | Sync tamamlandıktan sonra GET /commits | 200 + Commit listesi (sha, author, message, date, repositoryFullName, workType vb. – domain entity’ye göre) |
| CD-03 | Excluded commit listede olmamalı | Bir commit exclude et, GET /commits | Liste bu commit’i içermemeli (veya flag ile “excluded” işaretli olmamalı – implementation’a göre) |
| CD-04 | Tarih aralığı (varsa) | Endpoint’te startDate/endDate parametresi varsa farklı aralıklarla istek | Filtrelenmiş liste |
| CD-05 | Olmayan analiz | GET /commits var olmayan id | 404/400 |

### 6.2 Pull Requests

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| PR-01 | Sync öncesi boş | Sync yapılmadan GET /pull-requests | 200 + [] |
| PR-02 | Sync sonrası PR listesi | PR sync tamamlandıktan sonra GET /pull-requests | 200 + PR listesi (integration’dan gelen alanlar: state, reviews, hasConflicts, bottlenecks vb.) |
| PR-03 | PR – commit eşleşmesi | Aynı analiz için GET /commits ve GET /pull-requests; PR’a bağlı commit’ler commit listesinde de olmalı (PR-commit ilişkisi tutarlı) | Commit sayıları ve PR–commit ilişkisi tutarlı |
| PR-04 | Olmayan analiz | GET /pull-requests var olmayan id | 404/400 |

---

## 7. Metrik Widget’ları (Git Work Type ve Diğer Metrikler)

**Base path:** `GET /api/v1/development-analyses/{analysisId}/metrics/{widgetType}`  
**Query (tipik):** startDate, endDate (ISO date); verilmezse son 30 gün varsayılır.

### 7.1 Widget tipleri (kapsanacak)

- COMMIT_WORK_TYPE_BREAKDOWN – New Work, Legacy Refactor, Help Others, Churn dağılımı  
- GIT_CONTRIBUTION_TREND – Impact score trend  
- GIT_CODE_VOLUME – Eklenen/silinen satır  
- GIT_SUMMARY_SCORECARD – Toplam impact score  
- GIT_COMMIT_LIST – Commit listesi (filtrelenmiş)  
- GIT_PR_LIST – PR listesi  
- GIT_ACTIVITY_TREND – Günlük commit/PR sayısı  
- GIT_TOP_CONTRIBUTORS – Impact score’a göre katkıda bulunanlar  
- GIT_PR_OVERVIEW – PR throughput  

### 7.2 Widget test senaryoları

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| W-01 | Geçerli widget + tarih aralığı | GET /metrics/COMMIT_WORK_TYPE_BREAKDOWN?startDate=2025-01-01&endDate=2025-01-31 | 200 + WidgetData (widgetType, title, data vb.) |
| W-02 | Tarih yok – varsayılan son 30 gün | GET /metrics/GIT_COMMIT_LIST (startDate/endDate yok) | 200 + son 30 güne ait veri |
| W-03 | Commit listesi – work type ile uyum | GET /commits ile alınan commit’lerin work type dağılımı; GET /metrics/COMMIT_WORK_TYPE_BREAKDOWN aynı analiz için | Toplam ve dağılım, commit listesi ve work type breakdown ile tutarlı (excluded commit’ler hariç) |
| W-04 | Summary scorecard – contribution trend uyumu | GIT_SUMMARY_SCORECARD toplamı, GIT_CONTRIBUTION_TREND ve commit listesinden hesaplanan toplam ile uyumlu | Sayısal tutarlılık (effective settings’teki multiplier’lar kullanılmış olmalı) |
| W-05 | Geçersiz widget tipi | GET /metrics/INVALID_WIDGET | 404 veya 400 |
| W-06 | Olmayan analiz | GET /metrics/... olmayan analysisId | 404/400 |
| W-07 | Tüm widget tipleri sırayla | Her bir GitWidgetType için aynı analysisId ve aynı tarih aralığı ile istek | Hepsi 200 + anlamlı WidgetData (boş data kabul edilir) |

---

## 8. Bottleneck API’leri

### 8.1 Genel bottleneck’ler (be-macro-git)

**Endpoint:** `GET /api/v1/development-analyses/{analysisId}/metrics/bottlenecks?startDate=&endDate=`

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| BN-01 | Tarih aralığı ile | GET startDate=2025-01-01, endDate=2025-01-31 | 200 + BottleneckResponse (commit/PR bottleneck’leri, rule selections’a göre) |
| BN-02 | Analizde bottleneck override (HIGH_CHURN threshold) | Global’da 40, analiz override’da 60; uygun commit/PR verisi ile | Tespit eşiği 60 kullanılır; sonuçlar buna göre |
| BN-03 | Kural kapalı (enabled: false) | Analiz veya global’da ilgili kural disabled | O bottleneck tipi sonuçlarda çıkmaz veya sayı 0 |

### 8.2 PR bottleneck’leri (be-macro-server)

**Base path:** `GET /api/v1/development-analyses/{analysisId}/metrics/pr`

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| PB-01 | PR bottleneck özeti | GET /metrics/pr/bottlenecks (startDate/endDate opsiyonel; yoksa son 30 gün) | 200 + PrBottleneckSummaryDto; summary + quickFix, mergeConflicts, highChurn, largeCommits, workTypeImbalance, hotspots |
| PB-02 | Drill-down – tek PR, tek tip | GET /metrics/pr/bottlenecks/{prId}/{bottleneckType} (örn. HIGH_CHURN) | 200 + PrBottleneckDrillDownDto; ilgili PR ve etkilenen commit bilgileri |
| PB-03 | Drill-down – commit SHA’lar | Aynı endpoint’te commit SHAs listesi dönüyor mu kontrol et | PR’a ait bottleneck’e bağlı commit’ler listelenir |
| PB-04 | Geçersiz prId veya bottleneckType | GET /bottlenecks/olmayan-pr-id/HIGH_CHURN | 404 |
| PB-05 | PR bottleneck – commit verisi ile uyum | Bir PR’ın commit’leri HIGH_CHURN tetikliyorsa; GET /commits’teki work type dağılımı ve bottleneck eşiği (effective settings) ile aynı PR için GET /pr/bottlenecks drill-down | Yüksek churn oranı ve drill-down’daki commit listesi tutarlı |

---

## 9. Commits ve Git Work Type Metrikleri Uyumu

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| AL-01 | Commit sayısı | GET /commits dönen liste sayısı; GET /metrics/GIT_COMMIT_LIST aynı tarih aralığı | Aynı analiz ve tarih aralığında sayılar uyumlu (pagination varsa toplam) |
| AL-02 | Work type sınıflandırması | Her commit için work type (NEW_WORK, REFACTOR, CHURN, HELP_OTHERS); COMMIT_WORK_TYPE_BREAKDOWN toplamları | Breakdown toplamı, commit listesindeki work type dağılımı ile aynı (effective settings’teki churnThresholdDays ve multiplier’lar kullanılmış olmalı) |
| AL-03 | Excluded commit – metrikten çıkma | Bir commit exclude edildikten sonra reanalyze/sync; COMMIT_WORK_TYPE_BREAKDOWN ve GIT_SUMMARY_SCORECARD | Excluded commit hem sayıya hem skora dahil edilmez |
| AL-04 | Churn threshold override | Analizde churnThresholdDays: 14 (global 7); commit’ler 8 gün içinde tekrar değişen dosyaya dokunuyorsa churn sayılır | 14 günlük pencere kullanılır; work type ve bottleneck sonuçları buna göre |

---

## 10. Pull Request Metrikleri ve Bottleneck Uyumu

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| AL-05 | PR listesi – bottleneck etiketleri | GET /pull-requests; her PR’da bottlenecks listesi (HIGH_CHURN, LARGE_COMMITS, …) | PR entity’de bottlenecks alanı dolu; GET /metrics/pr/bottlenecks özeti ile sayılar uyumlu |
| AL-06 | PR drill-down – commit SHAs | GET /metrics/pr/bottlenecks/{prId}/{bottleneckType}; dönen commit SHA’ları | Bu commit’ler GET /commits ve PR–commit ilişkisinde de aynı PR’a bağlı görünmeli |
| AL-07 | PR size sınıflandırması | effective-settings’teki smallPrLines, mediumPrMaxLines, largePrLines | PR listesi veya widget’ta size sınıfı (small/medium/large) bu eşiklere göre tutarlı |
| AL-08 | Draft/closed PR filtreleme | effective-settings includeDraftPrs: false, includeClosedPrs: false | Sadece ilgili PR’lar toplanır ve metriklerde görünür |

---

## 11. Edge Case’ler ve Hata Durumları

| ID | Senaryo | Adımlar | Beklenen |
|----|--------|--------|----------|
| ED-01 | UUID formatı geçersiz | GET/PUT/DELETE’te geçersiz UUID | 400 Bad Request |
| ED-02 | Body eksik (zorunlu alan) | POST create’te datasourceId veya name yok | 400 |
| ED-03 | Platform geçersiz | platform: "UNKNOWN" | 400 veya 200 (enum’da yoksa hata) |
| ED-04 | selectionMode + analysisMode uyumsuzluğu | single_repo + analysisMode: "separate", separateBy: "repositories" | Tek analiz oluşur (separate sadece çoklu seçimde anlamlı) |
| ED-05 | Boş organizasyon listesi (token geçersiz) | ALL_ACCESSIBLE ile create; token hatalı/eksik | 401/403 veya 200 + boş/partial sonuç (implementation’a göre) |
| ED-06 | Çok büyük repo listesi | ALL_ACCESSIBLE + separate by repositories, 1000+ repo | Timeout veya batch limit; hata mesajı anlamlı olmalı |
| ED-07 | Aynı isimle birden fazla analiz | Aynı name ile iki kez create | 200 (isim unique değilse izin verilebilir); listelemede ikisi de görünür |
| ED-08 | Effective settings – global kayıt yok | İlk kurulumda global settings hiç oluşturulmamışsa GET effective-settings | 500 veya bootstrap ile varsayılan oluşturulur; davranış net olmalı |
| ED-09 | Sync sırasında repo clone hatası | Geçersiz repositoryUrl veya erişim yok | Status FAILED; lastError dolu; kullanıcıya anlamlı mesaj |
| ED-10 | Reanalyze – veri yok | Hiç commit/PR yokken reanalyze | 200; bottleneck/widget sonuçları boş |

---

## 12. Özet Kontrol Listesi (Checklist)

- [ ] Global settings: GET, PUT (kısmi), reset; override izinleri aç/kapa  
- [ ] Development analysis: create (SINGLE_REPO, ALL_ACCESSIBLE combined/separate, FILTER_BY_ORG combined/separate by org/repo)  
- [ ] Create: settings, exclusionConfig, schedulerConfig, bottleneckOverrides (global izin açık/kapalı)  
- [ ] List: tümü, status ile, datasource ile; get by id  
- [ ] Update: name, description, settings, exclusion, scheduler, bottleneckOverrides  
- [ ] Delete: 204, cascade davranışı  
- [ ] Effective settings: merge global + analiz override’ları  
- [ ] Lifecycle: sync, reanalyze, pause, resume; status geçişleri  
- [ ] Excluded commits: list, add, remove; commit/metrik listesinden düşme  
- [ ] GET /commits, GET /pull-requests; sync öncesi/sonrası  
- [ ] Tüm widget tipleri; tarih aralığı ve varsayılan 30 gün  
- [ ] Commit–work type ve commit listesi–widget uyumu  
- [ ] PR bottleneck özeti ve drill-down; commit SHA uyumu  
- [ ] Edge case’ler: geçersiz UUID, eksik body, global yok, sync hatası  

Bu doküman, **BrofSource** veya benzeri bir araçla senaryolar otomatik/manuel koşturulurken referans olarak kullanılabilir. Yeni endpoint veya kural eklendiğinde ilgili bölüme yeni test case’ler eklenmelidir.
