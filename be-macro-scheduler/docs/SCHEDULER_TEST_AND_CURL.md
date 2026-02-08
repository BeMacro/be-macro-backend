# Scheduler test ve curl ile manuel akış

Bu dokümanda: (1) Backend ve UI ayağa kaldırma, (2) curl ile scheduler ayarları ve analiz override, (3) scheduler’ın terminal loglarıyla takibi anlatılır.

## 1. Backend ve UI ayağa kaldırma

**Specification modülü MapStruct hatası (IntelliJ'de "Unresolved compilation problems / domain cannot be resolved"):** IDE kendi derlemesinde hatalı mapper üretebiliyor. İki yol:

1. **Maven ile çalıştır (önerilen):** Run menüsünden **"BeMacro Server (Maven)"** konfigürasyonunu seçip çalıştırın; veya terminalde:
   ```bash
   cd be-macro-backend
   mvn spring-boot:run -pl be-macro-server -q -DskipTests
   ```
2. **IDE Spring Boot run kullanacaksan:** Önce Maven ile derleyip IDE'nin Maven çıktısını kullanmasını sağlayın:
   ```bash
   cd be-macro-backend
   mvn clean compile -pl be-macro-specification -am
   ```
   Ardından IntelliJ: **File → Settings → Build, Execution, Deployment → Build Tools → Maven → Runner** bölümünde **"Delegate IDE build/run actions to Maven"** işaretleyin. Sonra **Build → Rebuild Project** yapıp tekrar **BeMacroServerApplication** ile çalıştırın.

**Backend:**

```bash
cd be-macro-backend
mvn spring-boot:run -pl be-macro-server
# veya IDE'den "BeMacro Server (Maven)" run config ile çalıştır
```

Gerekli servisler: PostgreSQL (örn. 5433), RabbitMQ (5672). Port: 8080.

**UI:**

```bash
cd be-macro-ui
npm install
npm run dev
```

Varsayılan: http://localhost:5173 (Vite). API base: `http://localhost:8080/api/v1`.

---

## 2. Curl ile scheduler settings

Base URL: `http://localhost:8080/api/v1`.

**Global scheduler ayarlarını getir (development scope):**

```bash
curl -s http://localhost:8080/api/v1/settings/global-development/scheduler | jq
```

**Scheduler ayarlarını güncelle (test için run interval kısa: 1 dakika):**

```bash
curl -s -X PUT http://localhost:8080/api/v1/settings/global-development/scheduler \
  -H "Content-Type: application/json" \
  -d '{
    "schedulerEnabled": true,
    "fetchIntervalMinutes": 15,
    "reanalysisIntervalHours": 24,
    "runIntervalMinutes": 1
  }' | jq
```

Bilinen scope yoksa veya repo boşsa 404 döner. Scope adı path’te: `global-development`, ileride `specification` vb.

---

## 3. Analiz özelinde override (development)

Analiz bazlı scheduler ayarı, development analiz entity’sindeki `schedulerConfig` (embeddable) ile yapılır. Bu alan `PUT /api/v1/development-analyses/{id}` ile güncellenir; request gövdesinde `schedulerConfig` gönderilir.

**Mevcut bir analizi scheduler override ile güncellemek (örnek):**

```bash
# Önce analiz detayını al
curl -s http://localhost:8080/api/v1/development-analyses/{ANALYSIS_ID} | jq

# Scheduler override ile PATCH tarzı güncelleme (sadece schedulerConfig)
curl -s -X PUT http://localhost:8080/api/v1/development-analyses/{ANALYSIS_ID} \
  -H "Content-Type: application/json" \
  -d '{
    "schedulerConfig": {
      "schedulerEnabled": true,
      "fetchIntervalMinutes": 10
    }
  }' | jq
```

Override **kullanmadığın** bir analiz için bu alanı göndermeyin veya global ayarlar kullanılır.

---

## 4. Analiz başlatma ve scheduler’ın tetiklemesi

1. **Override’lı analiz:** Yukarıdaki gibi bir analizde `schedulerConfig` set edilmiş olsun; analiz RUNNING (veya scheduler’ın kabul ettiği) durumda olsun.
2. **Override’sız analiz:** Hiç `schedulerConfig` set etmediğiniz veya global’a bıraktığınız bir analiz başlatın (UI’dan veya `POST /development-analyses` + gerekirse `PUT` ile status/ayarlar).

Runner, `bemacro.scheduler.wake-up-interval-ms` (varsayılan 60 saniye) ile uyanır; `run_interval_minutes` (veya `SchedulerRunIntervalProvider`) dolduğunda `runDueAnalyses()` çalışır ve tüm provider’lar için `findReadyForSync(now)` / `findReadyForReanalysis(now)` çağrılır; due olan analizler için `triggerSync` / `triggerReanalysis` tetiklenir.

---

## 5. Terminal takibi (scheduler logları)

Backend’i terminalde çalıştırıyorsanız aşağıdaki logları görebilirsiniz:

- **Runner tick (interval dolunca):**  
  Scheduler’ın gerçekten çalıştığı an için özel bir “runDueAnalyses started” log’u yok; dolaylı olarak aşağıdaki satırlar görülür.

- **Sync tetiklemesi:**  
  `Scheduler triggering sync for DEVELOPMENT analysis: <uuid>` (DEBUG).

- **Reanalysis tetiklemesi:**  
  `Scheduler triggering reanalysis for DEVELOPMENT analysis: <uuid>` (DEBUG).

- **Hata:**  
  `Sync failed for DEVELOPMENT <uuid>: ...` veya `Scheduler failed for provider DEVELOPMENT: ...` (WARN).

DEBUG logları görmek için `application.yml` veya `application.properties` içinde:

```yaml
logging:
  level:
    com.bemacro.scheduler: DEBUG
```

**Hızlı test:** `runIntervalMinutes: 1` yaptıysanız, runner her ~1 dakikada bir due listesine bakar; due analiz varsa (nextSyncAt <= now, scheduler enabled, vb.) yukarıdaki “Scheduler triggering sync” log’u düşer. İlk sync zamanlaması ve “due” koşulları modülün repository/provider mantığına bağlıdır (örn. `DevelopmentAnalysisRepository.findReadyForSync`).

---

## Özet

| Adım | Ne yapılır |
|------|------------|
| 1 | `mvn clean compile -pl be-macro-specification -am` (gerekirse); backend + UI başlat. |
| 2 | `GET/PUT /api/v1/settings/global-development/scheduler` ile global scheduler ayarlarını oku/güncelle (curl veya UI). |
| 3 | Bir analizi `PUT /development-analyses/{id}` ile `schedulerConfig` vererek override’la; diğerini override’sız bırak. |
| 4 | Analizleri RUNNING vb. yapıp bekleyin; runner interval’ı (run_interval_minutes) kadar sonra due kontrolü yapılır. |
| 5 | Terminalde `com.bemacro.scheduler` DEBUG ile “Scheduler triggering sync/reanalysis” log’larını izleyin. |
