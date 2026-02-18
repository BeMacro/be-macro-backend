# Widget Export Module - Mimari Tasarım Planı

## Genel Bakış

`be-macro-widget-export` modülü, widget verilerini (tablo, chart vb.) Excel ve CSV formatlarına dönüştürerek indirilebilir dosyalar oluşturacak. Dosyalar veritabanında saklanacak, kullanıcı bazlı retention politikası uygulanacak.

---

## Mimari Kararlar

### Depolama: Hybrid DB Yaklaşımı (Performans-Odaklı)
- **Metadata** → `widget_export_jobs` tablosu (hızlı sorgular için)
- **Dosya içeriği** → `widget_export_file_contents` tablosu (ayrı tablo, sadece download'da JOIN)
- `@OneToOne(fetch = FetchType.LAZY)` ile metadata sorgulanırken dosya byte'ları yüklenmez
- PostgreSQL `BYTEA` tipi kullanılacak

### Retention Politikası
- Kullanıcı başına max N export saklanır (configurable, default: 50)
- Kullanıcı bir export'u "pin" edebilir (pinned olanlar silinmez)
- Yeni export oluşturulduğunda limit aşılırsa, en eski pinned olmayan export silinir
- Scheduled cleanup job ile orphan kayıtlar temizlenir

### Formatlar (Phase 1)
- **Excel (XLSX)** - Apache POI (SXSSFWorkbook - streaming API, düşük memory)
- **CSV** - OpenCSV
- PDF ileride eklenebilir (FormatExporter strategy pattern sayesinde)

---

## A. Modül Dizin Yapısı

```
be-macro-widget-export/
├── pom.xml
└── src/
    └── main/
        ├── java/com/bemacro/widgetexport/
        │   ├── domain/
        │   │   ├── entity/
        │   │   │   ├── ExportJob.java              # Export iş metadata (status, format, boyut vb.)
        │   │   │   ├── ExportFileContent.java       # Dosya byte içeriği (ayrı tablo, lazy load)
        │   │   │   └── ExportHistory.java           # Audit trail (kim, ne zaman, hangi widget)
        │   │   ├── enums/
        │   │   │   ├── ExportFormat.java             # XLSX, CSV
        │   │   │   └── ExportStatus.java             # PENDING, PROCESSING, COMPLETED, FAILED
        │   │   └── exception/
        │   │       ├── ExportErrorCode.java          # Module-specific error codes
        │   │       └── ExportException.java          # Extends BeMacroException
        │   │
        │   ├── application/
        │   │   ├── port/
        │   │   │   ├── input/
        │   │   │   │   └── WidgetDataFetcher.java   # Widget verisini çekmek için port
        │   │   │   └── output/
        │   │   │       ├── ExportJobRepository.java  # ExportJob persistence port
        │   │   │       └── ExportFileContentRepository.java # File content persistence port
        │   │   ├── service/
        │   │   │   ├── WidgetExportService.java      # Ana orkestratör
        │   │   │   ├── ExportHistoryService.java     # History CRUD
        │   │   │   └── ExportRetentionService.java   # Retention/cleanup iş mantığı
        │   │   └── model/
        │   │       ├── ExportRequest.java            # İstek DTO
        │   │       ├── ExportResponse.java           # Yanıt DTO
        │   │       ├── ExportStatusResponse.java     # Status check DTO
        │   │       ├── ExportHistoryResponse.java    # History item DTO
        │   │       └── ExportMetadata.java           # Widget başlık, kolon bilgileri
        │   │
        │   ├── infrastructure/
        │   │   ├── adapter/
        │   │   │   ├── persistence/
        │   │   │   │   ├── ExportJobPersistenceAdapter.java
        │   │   │   │   ├── ExportFileContentPersistenceAdapter.java
        │   │   │   │   └── repository/
        │   │   │   │       ├── ExportJobJpaRepository.java
        │   │   │   │       └── ExportFileContentJpaRepository.java
        │   │   │   └── messaging/
        │   │   │       ├── ExportEventProducer.java        # Async export için RabbitMQ producer
        │   │   │       └── ExportEventConsumer.java        # Async export consumer
        │   │   ├── exporter/
        │   │   │   ├── FormatExporter.java                 # Strategy interface
        │   │   │   ├── ExporterRegistry.java               # Auto-discovery registry
        │   │   │   ├── ExcelFormatExporter.java            # Apache POI XLSX
        │   │   │   └── CsvFormatExporter.java              # OpenCSV
        │   │   ├── config/
        │   │   │   ├── WidgetExportConfig.java             # Module config
        │   │   │   ├── WidgetExportProperties.java         # @ConfigurationProperties
        │   │   │   └── WidgetExportMessagingConfig.java    # Queue registration
        │   │   └── scheduler/
        │   │       └── ExportCleanupScheduler.java         # Periyodik cleanup
        │   │
        │   └── presentation/
        │       ├── controller/
        │       │   └── WidgetExportController.java         # REST endpoints
        │       └── advice/
        │           └── WidgetExportControllerAdvice.java   # Exception handling
        │
        └── resources/
            └── db/migration/
                └── V29__29_widget_export_tables.sql        # Flyway migration
```

---

## B. Core Abstraction'lar

### B.1 FormatExporter (Strategy Pattern)

```java
public interface FormatExporter {
    ExportFormat getFormat();
    void export(WidgetData data, ExportMetadata metadata, OutputStream outputStream);
    String getContentType();
    String getFileExtension();
}
```

### B.2 ExporterRegistry (Auto-Discovery)

```java
@Component
public class ExporterRegistry {
    private final Map<ExportFormat, FormatExporter> exporters;

    public ExporterRegistry(List<FormatExporter> exporterList) {
        this.exporters = exporterList.stream()
            .collect(Collectors.toMap(FormatExporter::getFormat, Function.identity()));
    }

    public FormatExporter getExporter(ExportFormat format) { ... }
}
```

### B.3 WidgetDataFetcher (Port)

```java
public interface WidgetDataFetcher {
    WidgetData fetchAllData(ExportRequest request);
    long estimateRowCount(ExportRequest request);
}
```

Bu port `WidgetRegistry.getData()` kullanarak widget verisini çeker. `page.size = Integer.MAX_VALUE` ile tüm veriyi paginate etmeden alır.

---

## C. Export Pipeline (Veri Akışı)

```
REST POST /api/v1/widget-exports
    │
    ▼
WidgetExportController.triggerExport(ExportRequest)
    │
    ▼
WidgetExportService.initiateExport()
    ├── 1. ExportJob entity oluştur (status=PENDING, DB'ye kaydet)
    ├── 2. estimateRowCount() ile veri büyüklüğünü tahmin et
    │       ├── <= syncThreshold (5000 row) → SYNC yol
    │       └── > syncThreshold → ASYNC yol (RabbitMQ event gönder)
    │
    ▼  (Sync veya Async Consumer'dan)
WidgetExportService.executeExport(jobId)
    ├── 1. ExportJob status → PROCESSING
    ├── 2. WidgetDataFetcher.fetchAllData() → tüm widget verisini çek
    ├── 3. ExporterRegistry.getExporter(format) → uygun exporter seç
    ├── 4. ByteArrayOutputStream oluştur
    ├── 5. FormatExporter.export(data, metadata, outputStream)
    ├── 6. byte[] → ExportFileContent entity'ye kaydet
    ├── 7. ExportJob status → COMPLETED, fileSize, rowCount güncelle
    ├── 8. Retention check → limit aşıldıysa eski export'ları sil
    └── 9. ExportHistory kaydı oluştur

    ▼
GET /api/v1/widget-exports/{id}/download
    ├── ExportFileContent'ten byte[] çek
    └── ResponseEntity<byte[]> olarak dön (Content-Disposition: attachment)
```

---

## D. Veritabanı Tasarımı

### D.1 ExportJob Entity

```java
@Entity
@Table(name = "widget_export_jobs")
public class ExportJob extends BaseEntity {
    private UUID analysisId;          // Hangi analysis için
    private String widgetType;        // "GIT.PR_LIST"
    @Enumerated(EnumType.STRING)
    private ExportFormat format;      // XLSX, CSV
    @Enumerated(EnumType.STRING)
    private ExportStatus status;      // PENDING, PROCESSING, COMPLETED, FAILED
    private String fileName;          // "PR_LIST_2026-02-18_a1b2c3d4.xlsx"
    private Long fileSize;            // bytes
    private String contentType;       // MIME type
    private Long rowCount;            // Kaç satır export edildi
    private String createdBy;         // Kullanıcı
    private boolean pinned;           // Kullanıcı tarafından sabitlendi mi
    private Instant startedAt;
    private Instant completedAt;
    private Long durationMs;
    private String errorMessage;
    private String filtersJson;       // Uygulanan filtreler (audit için)
}
```

### D.2 ExportFileContent Entity (Ayrı Tablo - Performans İçin)

```java
@Entity
@Table(name = "widget_export_file_contents")
public class ExportFileContent extends BaseEntity {
    @Column(name = "export_job_id", unique = true)
    private UUID exportJobId;

    @Lob
    @Column(name = "file_data", columnDefinition = "BYTEA")
    private byte[] fileData;          // Dosya içeriği
}
```

**Neden ayrı tablo?**
- `widget_export_jobs` tablosu listelenirken, filtrelenirken byte[] yüklenmez
- Sadece download endpoint'inde `widget_export_file_contents` JOIN edilir
- Bu sayede history sorguları hızlı kalır

### D.3 ExportHistory Entity

```java
@Entity
@Table(name = "widget_export_history")
public class ExportHistory extends BaseEntity {
    private UUID exportJobId;
    private UUID analysisId;
    private String widgetType;
    @Enumerated(EnumType.STRING)
    private ExportFormat format;
    @Enumerated(EnumType.STRING)
    private ExportStatus status;
    private Long rowCount;
    private Long fileSize;
    private Long durationMs;
    private Instant occurredAt;
    private String createdBy;
    private String errorMessage;
}
```

### D.4 Flyway Migration (V29)

```sql
-- widget_export_jobs: Export iş metadata
CREATE TABLE IF NOT EXISTS widget_export_jobs (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP NOT NULL,
    last_modified_at TIMESTAMP NOT NULL,
    version BIGINT,
    analysis_id UUID NOT NULL,
    widget_type VARCHAR(100) NOT NULL,
    format VARCHAR(10) NOT NULL CHECK (format IN ('XLSX', 'CSV')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING','PROCESSING','COMPLETED','FAILED')),
    file_name VARCHAR(255),
    file_size BIGINT,
    content_type VARCHAR(100),
    row_count BIGINT,
    created_by VARCHAR(100),
    pinned BOOLEAN DEFAULT FALSE,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    duration_ms BIGINT,
    error_message VARCHAR(500),
    filters_json TEXT
);

CREATE INDEX idx_export_job_status ON widget_export_jobs(status);
CREATE INDEX idx_export_job_created_by ON widget_export_jobs(created_by);
CREATE INDEX idx_export_job_analysis_id ON widget_export_jobs(analysis_id);

-- widget_export_file_contents: Dosya byte içeriği (ayrı tablo, performans için)
CREATE TABLE IF NOT EXISTS widget_export_file_contents (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP NOT NULL,
    last_modified_at TIMESTAMP NOT NULL,
    version BIGINT,
    export_job_id UUID NOT NULL UNIQUE REFERENCES widget_export_jobs(id) ON DELETE CASCADE,
    file_data BYTEA NOT NULL
);

-- widget_export_history: Audit trail
CREATE TABLE IF NOT EXISTS widget_export_history (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP NOT NULL,
    last_modified_at TIMESTAMP NOT NULL,
    version BIGINT,
    export_job_id UUID NOT NULL,
    analysis_id UUID NOT NULL,
    widget_type VARCHAR(100) NOT NULL,
    format VARCHAR(10) NOT NULL,
    status VARCHAR(20) NOT NULL,
    row_count BIGINT,
    file_size BIGINT,
    duration_ms BIGINT,
    occurred_at TIMESTAMP NOT NULL,
    created_by VARCHAR(100),
    error_message VARCHAR(500)
);

CREATE INDEX idx_export_history_analysis_id ON widget_export_history(analysis_id);
CREATE INDEX idx_export_history_created_by ON widget_export_history(created_by);
CREATE INDEX idx_export_history_occurred_at ON widget_export_history(occurred_at);
```

---

## E. REST API Tasarımı

| Method | Endpoint | Açıklama |
|--------|----------|----------|
| POST | `/api/v1/widget-exports` | Export başlat (sync veya async) |
| GET | `/api/v1/widget-exports/{id}/status` | Async export durumunu sorgula |
| GET | `/api/v1/widget-exports/{id}/download` | Dosyayı indir |
| GET | `/api/v1/widget-exports/history` | Export geçmişini listele (paginated) |
| PATCH | `/api/v1/widget-exports/{id}/pin` | Export'u sabitle/kaldır |
| DELETE | `/api/v1/widget-exports/{id}` | Export'u sil |

### Request/Response Örnekleri

**POST /api/v1/widget-exports**
```json
{
  "widgetType": "GIT.PR_LIST",
  "analysisId": "uuid",
  "format": "XLSX",
  "dateRange": { "startDate": "2026-01-01", "endDate": "2026-02-18" },
  "filters": { "status": "MERGED" },
  "sort": { "field": "createdAt", "direction": "DESC" },
  "title": "PR Listesi - Ocak 2026"
}
```

**Response (Sync - küçük veri)**
```json
{
  "success": true,
  "data": {
    "exportId": "uuid",
    "status": "COMPLETED",
    "downloadUrl": "/api/v1/widget-exports/{id}/download",
    "widgetType": "GIT.PR_LIST",
    "format": "XLSX",
    "rowCount": 150,
    "fileSize": 45230
  }
}
```

**Response (Async - büyük veri)**
```json
{
  "success": true,
  "data": {
    "exportId": "uuid",
    "status": "PROCESSING",
    "statusUrl": "/api/v1/widget-exports/{id}/status",
    "widgetType": "GIT.PR_LIST",
    "format": "XLSX",
    "estimatedRows": 25000
  }
}
```

---

## F. Retention (Saklama) Politikası

```
Kullanıcı başına max export sayısı: 50 (configurable)
    │
    ├── pinned = true → Asla otomatik silinmez
    └── pinned = false → FIFO (en eski ilk silinir)

Yeni export oluşturulduğunda:
    1. Kullanıcının toplam export sayısını say (pinned hariç)
    2. Limit aşıldıysa → en eski unpinned export'ları sil
    3. Hem ExportJob hem ExportFileContent CASCADE ile silinir

Scheduled Cleanup (saatte bir):
    - status=FAILED olan 24 saatten eski job'ları sil
    - Orphan ExportFileContent kayıtlarını temizle
```

---

## G. Entegrasyon Noktaları

### G.1 be-macro-widget ile Entegrasyon
- `WidgetRegistry.getData(request)` çağrısı ile widget verisini çeker
- `WidgetRequest` abstract olduğu için, `ObjectMapper.convertValue()` ile `@JsonTypeInfo` discriminator kullanarak doğru alt sınıfa deserialize edilir
- `TableWidgetData.rows`, `TableWidgetData.columns` yapısı doğrudan exporter'lara aktarılır
- `InteractionConfig.exportEnabled` kontrolü ile export desteklenmeyen widget'lar reddedilir

### G.2 be-macro-messaging ile Entegrasyon
- Yeni queue'lar `MessagingConstants`'a eklenir
- `ExportEventProducer` → `MessagePublisher.publishAsync()` kullanır
- `ExportEventConsumer` → `BaseMessageConsumer<T>` extend eder

### G.3 Konfigürasyon (application.properties)
```properties
bemacro.widget-export.sync-threshold-rows=5000
bemacro.widget-export.max-export-rows=100000
bemacro.widget-export.max-exports-per-user=50
bemacro.widget-export.cleanup-interval-ms=3600000
bemacro.widget-export.failed-job-retention-hours=24
```

---

## H. Maven Bağımlılıkları

**Yeni kütüphaneler:**
- `org.apache.poi:poi-ooxml:5.2.5` → Excel XLSX (SXSSFWorkbook streaming API)
- `com.opencsv:opencsv:5.9` → CSV export

**Mevcut modül bağımlılıkları:**
- `be-macro-widget` → WidgetRegistry, WidgetData, WidgetRequest
- `be-macro-common` → ApiResponse, PageResponse
- `be-macro-domain` → BaseEntity
- `be-macro-exception` → BeMacroException, ErrorCodeProvider
- `be-macro-messaging` → MessagePublisher, BaseMessageConsumer, QueueRegistrar

**Değişiklik gereken mevcut dosyalar:**
1. `/pom.xml` → `<module>be-macro-widget-export</module>` ekle + dependency management
2. `be-macro-server/pom.xml` → `be-macro-widget-export` dependency ekle
3. `be-macro-messaging/.../MessagingConstants.java` → Yeni queue/routing key constant'ları ekle

---

## I. Uygulama Sırası (Implementation Steps)

1. **Parent POM + Module Skeleton** → pom.xml'ler, dizin yapısı
2. **Domain Layer** → Entity'ler, Enum'lar, Exception'lar
3. **Flyway Migration** → V29 SQL script
4. **Persistence Layer** → Repository port'ları, JPA repository'ler, adapter'lar
5. **Messaging Constants** → MessagingConstants'a yeni constant'lar
6. **Exporter Strategy** → FormatExporter interface, ExporterRegistry, CsvExporter, ExcelExporter
7. **Application Services** → WidgetExportService, ExportHistoryService, ExportRetentionService
8. **WidgetDataFetcher** → Widget verisini çeken adapter
9. **Messaging Infrastructure** → Queue registration, Producer, Consumer
10. **REST Layer** → Controller, ControllerAdvice, Request/Response DTO'lar
11. **Configuration** → Properties, Config, Cleanup Scheduler
12. **Server Module Wiring** → be-macro-server'a dependency ekleme
