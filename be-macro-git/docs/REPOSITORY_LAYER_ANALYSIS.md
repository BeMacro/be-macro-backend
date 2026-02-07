# be-macro-git – Repository Katmanı Analizi

**Amaç:** Find/update/delete çeşitliliğini azaltmak, tekrarları kaldırmak, mimari bakışla sadeleştirmek.  
**İlke:** Gereğinden fazla CRUD metodu yerine criteria tabanlı tek nokta + gerekli özel metotlar.

---

## 1. Mevcut Durum Özeti

| Repository | find* sayısı | delete* sayısı | save/count | Not |
|------------|--------------|----------------|------------|-----|
| DevelopmentAnalysisRepository | 8 | 1 | 1, 1, 1 | findById, findByDatasourceId, findByStatus, findAllActive, findReadyForSync, findReadyForReanalysis, findByRepositoryFullName, findAll |
| CommitRepository | 4 + 2 deprecated | 3 | 2, 3 | find(criteria), findBySha, findShas(criteria), findShasBy* (deprecated); count(criteria), countByRepositoryFullName, findShas* |
| PullRequestRepository | 4 | 4 | 2, 1 | find(criteria), findById, findByDevelopmentAnalysisIdAndExternalId, findByCommitSha; deleteBy* 3 + deleteAll |
| PullRequestCommitRepository | 4 | 3 | 2, 1 | findById, findByPrId*, findByCommitSha, exists*; deleteByPrId, deleteByPrIdAndCommitSha, deleteById |
| PrBottleneckRepository | 3 | 3 | 2, 1 | findByPrId, findByPrIdAndBottleneckType, findByAnalysisIdAndDateRange; deleteByPrIdAndBottleneckType, deleteByPrId, deleteById; countByAnalysisIdAndBottleneckType |
| DevelopmentAnalysisRuleConfigRepository | 0 | 1 | 2 | save, saveAll, deleteByDevelopmentAnalysisId |
| PullRequestSyncStateRepository | 1 | 1 | 1 | findByDevelopmentAnalysisId, deleteByDevelopmentAnalysisId, save |
| GlobalDevelopmentAnalysisSettingsRepository | 1 | 0 | 1 | find(), save |
| FileChangeRepository | 2 | 1 | 2 | findById, findByCommitSha; deleteByCommitSha, save, saveAll |

---

## 2. Kademe 1’de Kaldırılan Kullanılmayan Metotlar (Yapıldı)

- **CommitRepository:** `countByRepositoryFullName` kaldırıldı.  
- **CommitRepository:** `findShasByDevelopmentAnalysisId`, `findShasByDevelopmentAnalysisIdAndRepositoryFullName` kaldırıldı; tek çağrı `CommitCollectionService` içinde `findShas(CommitFilterCriteria.byAnalysis(...))` kullanacak şekilde güncellendi.
- **PullRequestRepository:** `findByCommitSha` kaldırıldı.
- **PullRequestCommitRepository:** `findById`, `findByCommitSha`, `existsByPrIdAndCommitSha`, `deleteByPrIdAndCommitSha` kaldırıldı.
- **PrBottleneckRepository:** `deleteById`, `countByAnalysisIdAndBottleneckType` kaldırıldı.
- **CommitRepositoryAdapter:** Kullanılmayan `mapEntityToDomainWithFileChanges` private metodu kaldırıldı.
- **JPA katmanı:** İlgili kullanılmayan metotlar `CommitJpaRepository`, `PullRequestJpaRepository`, `PullRequestCommitJpaRepository`, `PrBottleneckJpaRepository` içinden kaldırıldı; gereksiz import’lar temizlendi.

---

## 3. Mimari Öneri – Kademe 2 (İsteğe Bağlı)

- **CommitRepository / PullRequestRepository:** Zaten `find(criteria, pageable)` + `count(criteria)` var; bu yapı “tek find, kriterle” prensibine uygun. Ek find* metotları sadece gerçekten sık kullanılan özel senaryolar için kalsın.
- **DevelopmentAnalysisRepository:** Çok sayıda find* (findByDatasourceId, findByStatus, findAllActive, findReadyForSync, findReadyForReanalysis, findByRepositoryFullName, findAll) var. İleride `DevelopmentAnalysisFilterCriteria` + `find(criteria)` + `findById(id)` ile tek noktada toplanabilir; scheduler ve servisler criteria ile çağırır. Bu refactor ayrı bir adım olarak yapılabilir.
- **FileChangeRepository:** Uygulama katmanında hiç inject edilmiyor; sadece CommitRepository adapter içinde JPA kullanılıyor. Port/adapter tamamen kaldırılıp commit tarafında JPA’ya devam edilebilir (isteğe bağlı).

---

## 4. Yapılan Temizlik (Kademe 1)

1. Deprecated `findShasBy*` kaldırıldı; tek çağrı `findShas(CommitFilterCriteria.byAnalysis(...))` kullanacak şekilde güncellendi.
2. Yukarıdaki dead metotlar port, adapter ve (gerekiyorsa) JPA katmanından kaldırıldı.
3. Gereksiz import’lar temizlendi.

Bu doküman, “kademe kademe” ilerlerken repository katmanının nerede olduğunu ve sonraki adımda nereye götürülebileceğini göstermek için güncellenebilir.
