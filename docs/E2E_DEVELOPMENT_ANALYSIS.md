# Development Analysis – Uçtan Uca (E2E) Test Senaryoları

Bu doküman, Development Analysis akışının uçtan uca nasıl test edileceğini adım adım tanımlar: analiz oluşturma, sync, metrik doğruluğu, bottleneck boş durumu ve analiz silme.

## Ön koşullar

- Backend çalışıyor: `http://localhost:8080` (veya `VITE_API_BASE_URL`)
- En az bir **datasource** tanımlı ve bağlantı başarılı
- Test için kullanılacak **repository** bilgisi (URL, branch, erişim token’ı)

---

## 1. Analiz başlatma (oluşturma + sync)

### 1.1 Analiz oluşturma

- **UI:** Settings / Datasource’a gir → ilgili datasource’u seç → “Development Analysis” / “Analiz oluştur” → sihirbazı doldur (kaynak, tarih aralığı, metrik ayarları, bottleneck kuralları) → Oluştur.
- **API:**  
  `POST /api/v1/development-analyses`  
  Body: `datasourceId`, `name`, `repositoryFullName` / `repositoryUrl`, `selectionMode`, `startDate`, `endDate` vb. (bkz. `CreateDevelopmentAnalysisRequest`).

Beklenen: `201` veya `200`, dönen analiz `id` ve `status` (örn. `PENDING`).

### 1.2 Sync tetikleme (analiz başlatma)

- **UI:** Analiz detay sayfasında “Sync” / “Start” / “Analizi başlat” benzeri buton.
- **API:**  
  `POST /api/v1/development-analyses/{analysisId}/sync`

Beklenen: `200`, body’de `triggered: true` benzeri bir sonuç. Analiz durumu `RUNNING` olur, ardından commit/PR toplama biterken `IDLE` veya `FINISHED`’a geçer.

### 1.3 Doğrulama

- `GET /api/v1/development-analyses/{id}` → `status` değişimi (RUNNING → IDLE/FINISHED).
- `GET /api/v1/development-analyses/{id}/commits` → sayfalı commit listesi; en az bir commit gelmeli (repo boş değilse).
- `GET /api/v1/development-analyses/{id}/pull-requests` → PR listesi (SCM entegrasyonu varsa).

---

## 2. Metrik doğruluğu (commit ve PR)

### 2.1 Commit metrikleri

- **Endpoint:**  
  `GET /api/v1/development-analyses/{analysisId}/metrics/commits?...`  
  (veya projedeki commit widget/metric endpoint’i; query’de tarih aralığı vb. olabilir.)

Kontrol:

- Dönen commit sayısı, `GET .../commits` ile tutarlı olmalı.
- Her commit için beklenen alanlar: `sha`, `author`, `date`, `message`, ve varsa work type / satır sayıları (new, deleted, refactor, churn, help others).

### 2.2 PR metrikleri

- **Endpoint:**  
  `GET /api/v1/development-analyses/{analysisId}/metrics/pr` veya `/metrics/prs` (proje path’ine göre).

Kontrol:

- PR listesi, `GET .../pull-requests` ile uyumlu.
- PR bazlı metrikler (örn. satır sayıları, work type dağılımı) commit toplamlarıyla mantıksal olarak tutarlı olmalı.

### 2.3 Work type dağılımı (Refactor / Churn / New Work)

- **Widget / endpoint:** Commit ve PR work type widget’ları veya ilgili metrik endpoint’leri.
- Beklenen: New Work, Churn, Refactor, Help Others dağılımı anlamlı; tamamı tek tipte (örn. sadece New Work) olmamalı.  
- **Refactor’ın 0 gelmesi:** Olası nedenler ve inceleme adımları için bkz. `be-macro-git/docs/REFACTOR_WORK_TYPE_INVESTIGATION.md`.

---

## 3. Bottleneck olmadığında boş değerler

- **Endpoint:**  
  `GET /api/v1/development-analyses/{analysisId}/metrics/bottlenecks?startDate=...&endDate=...`

Beklenen:

- Bottleneck yoksa: `200`, body’de boş liste veya “no bottlenecks” anlamına gelen yapı (örn. `[]` veya `items: []`).  
- Hata yerine boş liste dönmeli; `500` veya anlamsız dolu liste olmamalı.

UI’da: Bottleneck sekmesi “No bottlenecks detected” veya eşdeğeri göstermeli, hata mesajı vermemeli.

---

## 4. Analiz silme

- **UI:** Analiz detayında “Delete” / “Analizi sil” → onay.
- **API:**  
  `DELETE /api/v1/development-analyses/{analysisId}`

Beklenen: `204 No Content` (veya dokümente edilen başarı kodu).

Doğrulama:

- `GET /api/v1/development-analyses/{id}` → `404`.
- Aynı `id` ile commits/PRs/metrics çağrıları artık 404 veya boş/uygun hata dönmeli.

---

## 5. Mevcut API smoke test script’i

`be-macro-backend/scripts/api-test.sh` şu anda:

- Analiz listesi,
- İlk analiz için detay, commits, pull-requests, bottlenecks,
- Health check

yapıyor. E2E’yi otomatikleştirmek için bu script’e eklenebilecekler:

- `POST /development-analyses` ile test analizi oluşturma (datasource id ve repo bilgisi env’den veya parametre),
- `POST .../sync` ile sync tetikleme,
- Bir süre bekleyip commit/bottleneck sayılarını kontrol etme,
- `DELETE .../analyses/{id}` ile temizlik.

Bu adımlar datasource ve repo’ya bağımlı olduğu için script’e opsiyonel parametreler (ör. `E2E_DATASOURCE_ID`, `E2E_REPO_FULL_NAME`) ile eklenebilir.

---

## 6. Kademeli kontrol listesi (özet)

| Adım | Ne test edilir | Beklenen |
|------|-----------------|----------|
| 1 | Analiz oluştur | 201/200, geçerli `id` |
| 2 | Sync tetikle | 200, `triggered` |
| 3 | Analiz durumu | RUNNING → IDLE/FINISHED |
| 4 | Commit listesi | En az 1 commit (repo doluysa) |
| 5 | PR listesi | SCM’e göre 0 veya N PR |
| 6 | Commit metrikleri | Sayı ve alanlar tutarlı |
| 7 | PR metrikleri | Sayı ve alanlar tutarlı |
| 8 | Work type (refactor dahil) | Refactor/Churn/New dağılımı anlamlı (detay: REFACTOR_WORK_TYPE_INVESTIGATION.md) |
| 9 | Bottleneck yokken | 200, boş liste / “no bottlenecks” |
| 10 | Analiz sil | 204, sonrasında 404 |

Bu senaryolar hem manuel hem de (script veya test kodu ile) yarı otomatik E2E olarak kullanılabilir.
