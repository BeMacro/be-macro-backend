# Be Macro - Proje ve Mimari Bağlamı (Gem Context)

Bu doküman, "Be Macro" projesi için geliştirilen yapay zeka asistanına (Gem) proje bağlamını, iş mantığını ve mimari hedefleri öğretmek amacıyla hazırlanmıştır.

## 1. Proje Vizyonu ve Amacı

**Be Macro**, bir yazılım geliştirme ekibi için "Kıdemli Ürün Yöneticisi" ve "Süreç Mimarı" rolünü üstlenen, SDLC (Yazılım Geliştirme Yaşam Döngüsü) zekası sağlayan bir platformdur.

**Temel Hedef:** Sadece veri toplamak değil; süreçteki darboğazları tespit etmek, ekiplere stratejik rehberlik sunmak ve sürekli iyileştirme (Kaizen) kültürünü veriye dayalı olarak inşa etmektir.

**Yaklaşım:**
*   **Veri Odaklı:** Kararlar "hislerle" değil, ölçülebilir metriklerle (DORA, Cycle Time, Flow Efficiency) alınır.
*   **Süreç Odaklı:** Sadece "ne" yapıldığına değil, "nasıl" yapıldığına (akış verimliliği, bekleme süreleri) odaklanılır.
*   **Modüler Mimari:** SDLC'nin her aşaması (Planlama, Kodlama, Test, Dağıtım) bağımsız ama entegre modüller olarak tasarlanmıştır.

## 2. Mimari Genel Bakış

Proje, **Java / Spring Boot** tabanlı, **Çok Modüllü (Multi-Module)** bir Maven yapısına sahiptir. Mimari, **Domain-Driven Design (DDD)** prensiplerine ve **Katmanlı Mimari (Layered Architecture)** desenine dayanır.

### Temel Katmanlar

1.  **Domain (Çekirdek):** İş kurallarının, entity'lerin ve value object'lerin bulunduğu, framework bağımsız katman.
    *   Örn: `be-macro-domain`, `be-macro-git/domain`, `be-macro-specification/domain`.
2.  **Application (Uygulama):** Kullanım senaryolarını (Use Case) yöneten servis katmanı.
3.  **Infrastructure (Altyapı):** Veritabanı erişimi, dış servis entegrasyonları gibi teknik detayların bulunduğu katman.
4.  **Integration (Entegrasyon):** Harici araçlarla (Jira, GitHub vb.) konuşan adaptörler.
    *   `be-macro-integration-core`: Ortak arayüzler.
    *   `be-macro-integration-jira`, `be-macro-integration-github`: Spesifik implementasyonlar.
5.  **Widget (Sunum/Raporlama):** UI tarafına veri sağlayan esnek raporlama motoru.
    *   Veriler `TableWidget`, `ScorecardWidget` gibi soyut yapılarla sunulur.

## 3. Ana Modüller ve İş Mantığı

Sistem, SDLC aşamalarına göre modüllere ayrılmıştır. Şu an odaklanılan iki ana modül şunlardır:

### 3.1. Specification Modülü (Planlama & Analiz)

Bu modül, işin "tanımlandığı" ve "planlandığı" aşamayı dijitalleştirir.

*   **Entegrasyonlar:** Azure DevOps, Jira.
*   **Temel Entity:** `SpecificationAnalysis`, `SpecificationItem` (User Story, Task, Bug).
*   **İş Mantığı:**
    *   Work Item'ların durum değişikliklerini izler.
    *   **Metrikler:**
        *   **Cycle Time:** Bir işin "In Progress" durumundan "Done" durumuna geçiş süresi.
        *   **Lead Time (Planlama):** İşin yaratılmasından (New) tamamlanmasına kadar geçen toplam süre.
        *   **Flow Efficiency:** İşin aktif olarak üzerinde çalışıldığı süre / Toplam geçen süre (Bekleme sürelerini ortaya çıkarır).
        *   **Work Type Allocation:** Yapılan işin ne kadarı "Yeni Özellik" (Value), ne kadarı "Hata Düzeltme" veya "Teknik Borç".
*   **Amaç:** "Görünmez darboğazları" (backlog'da bekleme, analiz eksikliği vb.) görünür kılmak.

### 3.2. Git / Development Modülü (Kodlama & İnşa)

Bu modül, işin "kodlandığı" ve "geliştirildiği" aşamayı analiz eder.

*   **Entegrasyonlar:** GitHub, GitLab, Bitbucket.
*   **Temel Entity:** `DevelopmentAnalysis`, `Commit`, `PullRequest`, `PrBottleneck`.
*   **İş Mantığı:**
    *   Commit ve PR verilerini `DevelopmentAnalysis` oturumları (snapshot) bazında toplar.
    *   **Metrikler (DORA Temelli):**
        *   **Lead Time for Changes:** Kodun commit edilmesinden PR'ın merge edilmesine (ve nihayetinde deploy'a) kadar geçen süre.
        *   **Deployment Frequency:** Ne sıklıkla ana dala (main/trunk) merge yapılıyor?
        *   **Change Failure Rate:** (İlerleyen aşamalarda) Hatalı PR veya revert oranları.
    *   **Kod Kalitesi Analizi:**
        *   **Work Type:** Commit'lerin içeriğine göre (New Work, Legacy Refactor, Churn, Help Others) sınıflandırılması.
        *   **PR Size & Review Time:** PR boyutlarının küçültülmesi ve review sürelerinin optimize edilmesi için metrikler.
*   **Bottleneck Detection:** Uzun süre bekleyen PR'lar, review edilmemiş kodlar gibi süreç tıkanıklıklarını otomatik tespit eder (`PrBottleneck`).

## 4. Teknik Prensipler ve Rehberlik

Yapay zeka asistanı (Gem) geliştirme yaparken şu prensiplere dikkat etmelidir:

1.  **Bounded Context:** Modüller arası sınırlar (Specification vs Git) korunmalı, doğrudan bağımlılık yerine event veya ortak id'ler üzerinden iletişim kurulmalıdır.
2.  **Configuration-Driven:** Analiz kuralları (örn. "Uzun süren PR nedir?") kod içinde değil, konfigürasyonlarda (`PolicyConfig`, `AnalysisSettings`) tutulmalıdır.
3.  **Widget-First UI:** UI'ya veri dönerken hardcoded JSON yerine, `be-macro-widget` kütüphanesindeki standart widget yapıları (Table, Chart) kullanılmalıdır.
4.  **Integration Abstraction:** Yeni bir araç ekleneceği zaman (örn. Trello), `integration-core` arayüzleri implemente edilmeli, ana iş mantığı değiştirilmemelidir.
