# be-macro-scheduler

Ortak scheduler kütüphanesi: analiz entity’leri (Development, Specification, DORA, vb.) için merkezi çalıştırıcı ve paylaşılan DTO/port sözleşmesi. bottleneck-core ile aynı mantık: core sadece port + runner sunar; **tablolar ve entity'ler implemente eden modülün kendi DB'sinde kalır**. Global scheduler ayarları için **repository (output) port** tanımlanır; her entegre eden modül (git, specification, be-macro-kit) kendi `scheduler_settings` tablosu ve entity'si ile bu port'u implement eder.

## Ne sağlar?

1. **Repository port (SchedulerSettingsRepository)** – Global scheduler ayarları için okuma/yazma sözleşmesi: `find()` ve `save(UpdateSchedulerSettingsRequest)`. Veri modülün kendi entity/tablosunda tutulur; scheduler modülü sadece port'u tanımlar, isteğe bağlı NoOp implementasyonu (`@ConditionalOnMissingBean`) sunar.
2. **Tek scheduler config tanımı** – `SchedulerConfig` embeddable; modüller kendi entity’lerinde `@Embedded` ile kullanabilir (isterseniz `@AttributeOverride` ile kolon adları). Per-analysis override analiz entity'sinde (embeddable) kalır; ayrı bir "per-analysis scheduler repository" port'u yoktur.
3. **Merkezi runner** – Tüm `SchedulableAnalysisProvider` bean’lerini bulur; periyodik olarak “sync/reanalysis zamanı gelmiş” analizleri tetikler.
4. **Kolay entegrasyon** – Yeni bir analiz tipi veya scope eklemek için modül bu kütüphaneyi dependency alır, `SchedulerSettingsRepository`'yi kendi tablosu/entity'si ile implement eder, `SchedulableAnalysisProvider` (ve isteğe bağlı `SchedulerRunIntervalProvider`) implement eder ve bean olarak kaydeder.
5. **Merkezi REST sözleşmesi** – Scheduler modülü tek yerde controller sunar: GET/PUT `/api/v1/settings/{scope}/scheduler`. Hangi scope’un nerede tanımlı olduğunu öğrenmek için sadece bu modüle bakılır; modüller port’u implement edip `SchedulerSettingsRepositoryRegistry`’ye scope adıyla kayıt yapar (örn. `"global-development"`, `"specification"`).

## Kullanım

### 1. Dependency ekle

```xml
<dependency>
    <groupId>com.bemacro</groupId>
    <artifactId>be-macro-scheduler</artifactId>
</dependency>
```

### 2. (İsteğe bağlı) Entity’de ortak config kullan

Entity’de scheduler alanı için kütüphanedeki embeddable kullanılabilir:

```java
@Entity
public class MyAnalysis {
    // ...
    @Embedded
    private com.bemacro.scheduler.domain.SchedulerConfig schedulerConfig;
}
```

Kolon adları farklıysa:

```java
@AttributeOverrides({
    @AttributeOverride(name = "schedulerEnabled", column = @Column(name = "my_scheduler_enabled")),
    @AttributeOverride(name = "fetchIntervalMinutes", column = @Column(name = "my_fetch_interval_minutes"))
})
@Embedded
private SchedulerConfig schedulerConfig;
```

### 3. Provider implement et

```java
@Component
@RequiredArgsConstructor
public class MyAnalysisSchedulerProvider implements com.bemacro.scheduler.application.port.input.SchedulableAnalysisProvider {

    private final MyAnalysisRepository repository;
    private final MyAnalysisService service;

    @Override
    public String getType() {
        return "MY_ANALYSIS"; // örn. SPECIFICATION, DORA
    }

    @Override
    public List<UUID> findReadyForSync(Instant now) {
        return repository.findReadyForSync(now).stream()
                .map(MyAnalysis::getId).toList();
    }

    @Override
    public void triggerSync(UUID analysisId) {
        service.triggerSync(analysisId);
    }

    // Opsiyonel: findReadyForReanalysis / triggerReanalysis
}
```

Repository tarafında “zamanı gelmiş” analizleri döndüren bir sorgu gerekir (scheduler açık, `nextSyncAt <= now`, status RUNNING/PAUSED değil).

### 4. Scheduler ayarları REST'i için scope kaydı

Scheduler ayarları tek controller üzerinden sunulur. Modülünüz `SchedulerSettingsRepository` implement ettiyse, bu repository'yi bir scope adıyla registry'ye kaydedin; REST path otomatik olarak `/api/v1/settings/{scope}/scheduler` olur:

```java
@Configuration
@RequiredArgsConstructor
public class SchedulerRegistryConfiguration {

    private final SchedulerSettingsRepositoryRegistry registry;
    @Qualifier("development")
    private final SchedulerSettingsRepository myScopeSchedulerRepository;

    @PostConstruct
    void register() {
        registry.register("global-development", myScopeSchedulerRepository);
    }
}
```

Böylece "scheduler API nerede, yeni scope nereye eklenir" sorusunun cevabı hep be-macro-scheduler; modül sadece port + kayıt sağlar.

## Konfigürasyon

| Property | Varsayılan | Açıklama |
|----------|------------|----------|
| `bemacro.scheduler.enabled` | `true` | Runner'ı açar/kapatır. |
| `bemacro.scheduler.wake-up-interval-ms` | `60000` | Runner'ın tetiklenme aralığı (ms); gerçek çalışma sıklığı settings'ten. |
| `bemacro.scheduler.run-interval-minutes` | `60` | Runner kaç dakikada bir sync/reanalysis kontrolü yapsın (SchedulerRunIntervalProvider yoksa). |

Runner aralığı: Modül bir `SchedulerRunIntervalProvider` bean'i verirse değer oradan gelir (aynı kaynak: GET/PUT `/settings/{scope}/scheduler` → `run_interval_minutes`). Detay: [docs/SCHEDULER_ENTITY_AND_DATA_FLOW.md](docs/SCHEDULER_ENTITY_AND_DATA_FLOW.md).

## Sınıf konumları (paket yapısı: application / domain / infrastructure / presentation)

- `com.bemacro.scheduler.domain.SchedulerConfig` – İsteğe bağlı paylaşılan embeddable config.
- `com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository` – Global scheduler ayarları için persistence sözleşmesi (find/save). Modül kendi entity/tablosunda veriyi tutar ve bu port'u implement eder.
- `com.bemacro.scheduler.application.port.output.SchedulerSettingsRepositoryRegistry` – Scope → repository eşlemesi; modüller kendi adapter’larını scope adıyla kaydeder.
- `com.bemacro.scheduler.presentation.controller.SchedulerSettingsController` – GET/PUT `/api/v1/settings/{scope}/scheduler`; registry üzerinden ilgili repository’ye yönlendirir.
- `com.bemacro.scheduler.application.port.input.SchedulableAnalysisProvider` – Modüllerin implement ettiği port.
- `com.bemacro.scheduler.application.port.input.SchedulerRunIntervalProvider` – Runner interval'ı modül ayarlarından sağlayan port.
- `com.bemacro.scheduler.application.service.AnalysisSchedulerRunner` – Periyodik sync/reanalysis tetikleyicisi.
- `com.bemacro.scheduler.presentation.dto.SchedulerSettingsDto` – GET scheduler response.
- `com.bemacro.scheduler.presentation.request.UpdateSchedulerSettingsRequest` – PUT/PATCH scheduler request.

Runner, classpath’te bulunan tüm `SchedulableAnalysisProvider` bean’lerini toplar; her poll’da `findReadyForSync(now)` / `findReadyForReanalysis(threshold)` ile due listesini alır ve `triggerSync` / `triggerReanalysis` çağırır.
