# Scheduler entity sözleşmesi ve veri akışı

## Amaç

Her ana modül (Git/Development, Specification, DORA, Settings, …) kendi **genel ayar entity'si** ile ilişkili bir **scheduler_settings** tablosu tutar. API aynı DTO/request'i kullanır; sadece scope (path) değişir: `/settings/global-development/scheduler`, `/settings/specification/scheduler` vb.

Scheduler modülü **veriyi kendi tablosunda tutmaz**. **SchedulerSettingsRepository** (application port output) ile global scheduler ayarları için okuma/yazma sözleşmesini tanımlar; her entegre eden modül kendi entity'si ve tablosu ile bu port'u implement eder (adapter). Veri akışı: **SchedulerSettingsRepository port → modül adapter'ı → modül entity/tablo**. Per-analysis override, analiz entity'sindeki embeddable (örn. `DevelopmentAnalysis.schedulerConfig`) olarak kalır; bu veri modülün kendi analysis repository'si (örn. DevelopmentAnalysisRepository) ile yüklenip kaydedilir; scheduler tarafında ayrı bir "per-analysis scheduler repository" port'u yoktur.

## Scheduler settings entity (tablo) sözleşmesi

Modül kendi persistence’ında aşağıdaki alanlara sahip bir entity tutar (tablo adı örn. `scheduler_settings`). JPA entity modülde tanımlıdır; scheduler modülü sadece DTO/request ve port’ları sağlar.

| Alan (DB / entity) | DTO/Request | Açıklama |
|--------------------|-------------|----------|
| `id` | `id` | PK (UUID). |
| `scheduler_enabled` | `schedulerEnabled` | Scheduler açık/kapalı. |
| `fetch_interval_minutes` | `fetchIntervalMinutes` | Analiz başına sync sıklığı (dakika). |
| `reanalysis_interval_hours` | `reanalysisIntervalHours` | Reanalysis sıklığı (saat). |
| `initial_sync_days` | `initialSyncDays` | İlk sync için geriye dönük gün. |
| `inactive_threshold_days` | `inactiveThresholdDays` | İnaktif eşik (gün). |
| `max_retries` | `maxRetries` | Maksimum deneme. |
| `retry_delay_ms` | `retryDelayMs` | Denemeler arası bekleme (ms). |
| **`run_interval_minutes`** | **`runIntervalMinutes`** | **Runner’ın kaç dakikada bir uyanacağı (tek değer; sync + reanalysis).** |

Eski alanlar (opsiyonel, geriye dönük uyumluluk): `scheduler_check_interval_minutes`, `reanalysis_check_interval_minutes` → yerine tek `run_interval_minutes` kullanılır.

## Veri akışı

### Global scheduler settings (SchedulerSettingsRepository port)

1. **Scheduler modülü** `SchedulerSettingsRepository` port'unu tanımlar: `Optional<SchedulerSettingsDto> find();` ve `SchedulerSettingsDto save(UpdateSchedulerSettingsRequest request);`.
2. **Modül (örn. be-macro-git)** bu port'u implement eder (örn. `DevelopmentSchedulerSettingsRepositoryAdapter`): `find()` global settings entity'den scheduler'ı okuyup DTO'ya map eder; `save(request)` global entity'yi güncelleyip kaydeder ve DTO döner. Veri modülün kendi `scheduler_settings` tablosunda (veya global entity ile ilişkili yapıda) kalır.
3. Use case (örn. GET/PUT scheduler ayarları) doğrudan global repository'ye değil, **SchedulerSettingsRepository** port'u üzerinden `find()` / `save()` çağırır; böylece "scheduler verisi nerede saklanıyor" sorusunun cevabı port implementasyonunda (modül adapter'ı) netleşir.
4. **Yeni modül (örn. be-macro-kit)** entegre ederken: kendi DB'sinde `scheduler_settings` (veya aynı sözleşmeye uygun) tablosu ve entity'si tanımlanır; `SchedulerSettingsRepository` implement edilir; seed/migration modülün kendi datasource/migration'ında yazılır. Aynı uygulamada birden fazla scope varsa `@Qualifier("development")` / `@Qualifier("specification")` ile bean ayrımı yapılabilir.

### Runner'ın ne sıklıkla çalışacağı

1. **Runner** (`com.bemacro.scheduler.application.service.AnalysisSchedulerRunner`), classpath’te bir `SchedulerRunIntervalProvider` bean’i arar.
2. Varsa **`getRunIntervalMinutes()`** çağrılır; değer **modülün global settings entity’sindeki scheduler_settings** kaydından okunur (aynı kaynak: GET/PUT `/settings/{scope}/scheduler` ile yönetilen tablo).
3. Yoksa `bemacro.scheduler.run-interval-minutes` (varsayılan 60) kullanılır.
4. Runner bu tek interval ile hem sync hem reanalysis kontrolünü aynı tick’te yapar.

Örnek (be-macro-git):

- `GlobalSettingsSchedulerRunIntervalProvider` → `DevelopmentSettingsUseCase.getGlobalSettings().getSchedulerSettings()` → `scheduler_settings.run_interval_minutes` (yoksa `scheduler_check_interval_minutes`, yoksa 60).

### Hangi analizlerin “due” olduğu

- **Sync:** Her `SchedulableAnalysisProvider` kendi repository’sini kullanır (örn. `DevelopmentAnalysisRepository.findReadyForSync(now)`). Analiz entity’sinde `nextSyncAt`, `schedulerEnabled` ve modülün global/analiz bazlı scheduler config’i kullanılır.
- **Reanalysis:** Aynı mantık; provider `findReadyForReanalysis(threshold)` ile “reanalysis zamanı gelmiş” kayıtları döner.

Yani “ne zaman çalışacak” = runner interval (scheduler_settings); “hangi analizler çalışacak” = her modülün kendi analiz entity ve repository’si.

## 4 ana modül için aynı mantık

1. Modülün bir **global settings** (veya scope’a özel settings) entity’si vardır.
2. Bu entity, **scheduler_settings** ile ilişkilidir (OneToOne veya benzeri).
3. Aynı **SchedulerSettingsDto** (`presentation.dto`) ve **UpdateSchedulerSettingsRequest** (`presentation.request`) kullanılır; endpoint path scope’a göre değişir.
4. Modül, **SchedulerSettingsRepository** (`application.port.output`) implement ederek global scheduler ayarlarının okuma/yazmasını kendi entity/tablosunda sağlar.
5. Modül, **SchedulerRunIntervalProvider** (`application.port.input`) implement ederse runner interval’ı bu settings’ten okur.
6. Modül, **SchedulableAnalysisProvider** (`application.port.input`) implement ederek “due” analizleri ve tetiklemeyi sağlar.

Bu yapı ile kullanıcı tek yerden “60 dakikada bir runner ayağa kalksın” ayarını yapar; değer modülün kendi DB’sinde tutulur ve provider üzerinden runner’a iletilir.
