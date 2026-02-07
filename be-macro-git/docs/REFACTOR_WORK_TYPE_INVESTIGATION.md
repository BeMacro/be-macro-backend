# Refactor Work Type İncelemesi – Neden Refactor 0 Gelebilir?

Bu doküman, Development Analysis’te **Refactor** satır sayısının (ve work type dağılımında refactor’ın) neden sıfır göründüğünü adım adım açıklar ve ne yapılabileceğini özetler.

---

## 1. Work type’lar nasıl hesaplanıyor?

- **Commit seviyesi:** `CommitMetricsCalculator` her commit için `FileChange` listesindeki her dosyanın `changedLines` listesine bakar. Her satır bir `ChangedLine` (tip: NEW, DELETED, MODIFIED).
- **Sınıflandırma:**
  - **NEW** → New Work (yeni eklenen satır).
  - **DELETED** → silinen satır (deletedLines; work type skorunda ayrı kullanılır).
  - **MODIFIED** → bu satırın “önceki değişiklikten bu yana kaç gün geçti” bilgisi kullanılır:
    - `daysSincePreviousModification()` = `currentState.commitDate() - previousState.commitDate()` (gün cinsinden).
    - Eğer **days ≤ churnThresholdDays** (örn. 21):
      - Aynı yazar → **Churn**
      - Farklı yazar → **Help Others**
    - Eğer **days > churnThresholdDays** (veya `previousState` yok, aşağıda):
      - **Refactor** (yazar fark etmez).

Yani refactor, “eskiden (threshold’dan önce) değiştirilmiş bir satıra şimdi tekrar dokunma” olarak tanımlanıyor.

- **PR seviyesi:** PR’daki tüm commit’lerin work type metrikleri toplanır (`PrMetricsCalculator`); refactor satırları da toplanır.

Kaynak: `CommitMetricsCalculator.java`, `ChangedLine.daysSincePreviousModification()`, `BlameExtractor`.

---

## 2. Refactor’ın 0 gelmesinin olası nedenleri

### 2.1 Commit’lerde `changedLines` boş veya hep NEW/DELETED

- Refactor **sadece MODIFIED** satırlardan üretilir. Eğer:
  - Hiç MODIFIED satır yoksa (tüm değişiklikler NEW veya DELETED),
  - veya `file.getChangedLines()` boş/eksikse,
  refactor sayısı doğal olarak 0 olur.

**Neden MODIFIED gelmeyebilir?**

- Blame/diff aşamasında sadece “bu commit’te hangi satırlar değişti” bilgisi üretiliyor; bir satır “aynı satırda içerik değişti” olarak işaretlenmezse MODIFIED yerine farklı tipler (veya atlama) olabilir.
- **Blame hata verirse:** `CommitCollectionService` içinde, `analyzeCommit` exception fırlatırsa commit **metadata only** (file changes boş) kaydediliyor. Yani birçok commit için `fileChanges` = `[]` olur; bu commit’lerde new/refactor/churn hepsi 0 görünür.
- Log’da şu mesajı aramak önemli: **“Saved commit … with empty file changes”**. Bu, blame’ın atladığı commit’leri gösterir; sayı yüksekse refactor (ve churn) eksik olur.

### 2.2 Tüm MODIFIED satırlar threshold içinde (Churn / Help Others)

- Eğer repo’da yapılan değişiklikler hep “kısa süre önce yazılmış” satırlara dokunuyorsa (days ≤ churnThresholdDays), tüm MODIFIED satırlar Churn veya Help Others’a gider; Refactor 0 kalır.
- Bu davranış tasarıma uygun; “gerçekten eski koda dokunma” yoksa refactor 0 olur.

### 2.3 Blame’da `previousState` veya `commitDate` eksik

- `daysSincePreviousModification()` için hem `previousState` hem `currentState` ve `commitDate` gerekli. Blame sonucu `previousState` doldurmazsa (örn. parent blame başarısız, RENAME’te parent’ta dosya yok) `days` null döner. Kodda **days == null** MODIFIED satırları **yine Refactor** sayıyor (güvenli varsayım: “eski bilinmeyen koda dokunma”). Yani bu durum refactor’ı artırır, 0 yapmaz.  
- Refactor’ın 0 olması için asıl senaryo: MODIFIED satır hiç yok veya tüm MODIFIED’lar threshold altında.

### 2.4 Veritabanında `changed_lines` boş

- Commit toplanırken blame çalışıp `changedLines` dolu kaydedilmiş mi? Eğer birçok commit “metadata only” kaydedildiyse DB’de `file_changes.changed_lines` boş veya çok az commit’te dolu olur. Metrikler bu commit’leri okuyunca refactor yine 0 kalır.

---

## 3. İnceleme adımları (kademeli)

1. **Log’da “Saved commit … with empty file changes” sayısı**  
   Sync sonrası kaç commit’in boş file changes ile kaydedildiğini kontrol et. Çoksa, refactor/churn eksikliği büyük ihtimalle buradan.

2. **Blame hatalarını incele**  
   “Failed to fully analyze commit …” veya “Blame failed …” benzeri log’lar var mı bak. Hangi dosya/commit’lerde blame atlanıyor (binary, çok büyük dosya, rename, vb.)?

3. **Tek bir commit’i DB’den kontrol et**  
   - `file_changes` tablosunda ilgili `commit_sha` için kayıt var mı?
   - `changed_lines` (JSONB) dolu mu? İçinde `type: "MODIFIED"` ve `previousState.commitDate` dolu olan satır var mı?

4. **churnThresholdDays değeri**  
   Global/analiz ayarında `churnThresholdDays` (örn. 21) nedir? Çok büyükse neredeyse her şey “recent” sayılıp Churn/Help Others’a gidebilir; refactor az çıkar. Çok küçükse daha çok satır refactor’a düşer.

5. **Unit test ile mantık doğrulama**  
   `CommitMetricsCalculatorTest` içinde “modified, same author, X days ago” senaryoları var; refactor/churn sınırı (threshold) testlerle uyumlu mu kontrol et.

---

## 4. Öneriler

- **Blame hata oranını düşür:** Büyük dosya, binary, aşırı rename senaryolarında blame’ı atlayıp sadece metadata kaydetmek yerine (veya ek olarak) “partial” file change (ör. sadece diff, blame’sız) kaydetmeyi değerlendir; en azından NEW/DELETED sayıları korunur.
- **Metrik tarafında tanı:** `CommitMetricsCalculator` içinde, commit’te **modifiedLines > 0 ama refactorLines == 0** (ve churn+helpOthers toplamı modified’a eşit) olduğunda debug/info log yazılabilir: “Commit X: modified=N, refactor=0 (all within threshold?)”. Böylece “refactor neden 0” sorusu log’dan takip edilebilir.
- **UI’da dağılım uyarısı:** Tüm commit’ler “New Work” veya “Churn” görünüyorsa, “Work type dağılımı sınırlı; refactor hesaplaması için blame verisi gerekir” benzeri bir bilgi mesajı gösterilebilir.

---

## 5. Özet

| Durum | Refactor neden 0? |
|-------|-------------------|
| Blame hata veriyor, commit’ler “metadata only” kaydediliyor | Hiç changedLines yok → new/churn/refactor hepsi 0 veya sadece sayılar eksik. |
| Tüm değişiklikler NEW/DELETED (hiç MODIFIED yok) | Refactor sadece MODIFIED’dan hesaplanıyor. |
| Tüm MODIFIED satırlar threshold günü içinde | Hepsi Churn/Help Others’a gidiyor. |
| DB’de changed_lines boş/eksik | Metrikler aynı sonucu verir. |

İlk kontrol: log’da **“Saved commit … with empty file changes”** ve **“Failed to fully analyze commit”** aramak. Sonrasında DB’de bir kaç commit için `changed_lines` içeriğine bakmak refactor 0 sorununu netleştirir.
