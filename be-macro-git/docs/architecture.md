# be-macro-git Mimari Dokümanı

Bu doküman, **be-macro-git** modülünün rolünü, commit ve pull request (PR) verilerinin nasıl toplandığını ve neden commit ile PR için farklı veri kaynakları kullanıldığını açıklar.

---

## 1. be-macro-git'in Rolü

**be-macro-git**, development analizi için **commit** ve **pull request** verilerinin tutulduğu servis katmanıdır. Bu modül:

- Commit ve PR verilerini **saklar** (kalıcı depolama),
- Development analysis ile ilişkilendirir,
- Metrik hesaplamaları (bottleneck, cycle time, vb.) ve widget’lar için tek veri kaynağı olarak kullanılır.

Verilerin **nereden** ve **nasıl** geldiği commit ile PR için farklıdır.

---

## 2. Commit Verisi: İç Mekanizma (JGit)

Commit verisi **be-macro-git içindeki JGit tabanlı mekanizma** ile üretilir; veri kaynağı olarak dış integration servisleri kullanılmaz.

- **JGit** ile repository clone/checkout yapılır, yerel git geçmişi okunur.
- **CommitAnalyzer** ve **RepositorySession** ile commit’ler parse edilir; branch-agnostic, incremental sync ve exclusion kuralları uygulanır.
- Blame analizi ile commit’ler zenginleştirilir.

**Neden integration’a gitmiyoruz?**

- Commit bilgisi git objelerinden standart ve yeterince zengin biçimde çıkarılabiliyor.
- Rate limit ve API çağrısı maliyeti olmadan, yerel analizle hızlı ve tam kontrol mümkün.
- Tanımı her platformda aynı: sha, author, date, message, diff vb. tek bir “commit” modeliyle taşınabilir.

Yani commit tarafında **tek bir tanım** yeterli; ek olarak her seferinde platforma özel bir şey tanımlamak gerekmiyor.

---

## 3. Pull Request Verisi: Integration Servisleri

PR verisi ise **integration servisleri** (GitHub, GitLab, Bitbucket, Azure DevOps vb.) üzerinden alınır. be-macro-git, PR’ları kendi içinde “hesaplamaz”; **ScmIntegrationPort** ile dışarıdaki SCM adapter’a (ör. be-macro-server’daki ScmIntegrationAdapter) istek atar, gelen **PullRequestResponse** listesini entity’ye dönüştürüp saklar.

**Neden PR için integration’a gidiyoruz?**

Çünkü PR’da **platforma özel, generic bir PR modelinde taşıması zor veya imkânsız** bilgiler vardır. Bunları her seferinde kendi modelimizde yeniden tanımlamak yerine, ilgili integration’ın API’sinden alıyoruz. Örnekler:

| Bilgi | Açıklama |
|--------|----------|
| **Revert bilgisi** | PR’ın bir revert olup olmadığı, revert edilen PR/commit bilgisi platform API’sinde (title, link, ilişkili commit vb.) tutulur. |
| **Approve / review bilgisi** | Onaylayan kişi, onay durumu (approved, changes requested), yorum, zaman bilgisi platforma özel yapılarda gelir. |
| **Conflict bilgisi** | PR’ın merge edilebilir olup olmadığı, conflict durumu (ör. `hasConflicts`) provider API’sinden döner; biz bunu generic **PullRequestResponse** içinde taşıyoruz. |
| **Platforma özel alanlar** | Draft durumu, merge strategy, label’lar, milestone, proje/board ilişkisi vb. platformdan platforma değişir. |

Bu bilgileri **tek bir generic PR modelinde** toplamak ya çok karmaşık ya da platformlar arası tutarsız olur. Bu yüzden:

- **Tanımı sürekli yeniden yapmak** yerine,
- **Integration servislerine gidip** platformun kendi API cevabını alıyoruz,
- integration-core’daki **ortak DTO** (PullRequestResponse) ile sadece ihtiyacımız olan alanları (reviews, hasConflicts, revert ile ilgili alanlar vb.) taşıyoruz.

Yani: PR verisi için “tek bir yerden, tek bir tanımla” ilerlemiyoruz; **kaynak her zaman ilgili SCM integration’ı**, be-macro-git ise bu veriyi alıp saklayan ve analiz eden taraftır.

---

## 4. Özet Akış

```
┌─────────────────────────────────────────────────────────────────────────┐
│                          be-macro-git                                      │
├─────────────────────────────────────────────────────────────────────────┤
│  COMMITS                                                                  │
│  • Veri kaynağı: JGit (iç mekanizma)                                     │
│  • CommitCollectionService → RepositorySession / CommitAnalyzer           │
│  • Clone + local history + blame → Commit entity → DB                      │
├─────────────────────────────────────────────────────────────────────────┤
│  PULL REQUESTS                                                            │
│  • Veri kaynağı: Integration servisleri (ScmIntegrationPort)             │
│  • PullRequestCollectionService → ScmIntegrationPort.fetchPullRequests     │
│  • GitHub/GitLab/Bitbucket/Azure API → PullRequestResponse → PR entity   │
│  • Revert, approve, conflict vb. bilgiler API yanıtından gelir             │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 5. İlgili Referanslar

- **ScmIntegrationPort**: `com.bemacro.git.application.port.output.ScmIntegrationPort` — PR (ve repo/org) verisi için çıkış portu; implementasyonu be-macro-server’da (ScmIntegrationAdapter).
- **CommitCollectionService**: JGit ile commit toplama.
- **PullRequestCollectionService**: ScmIntegrationPort ile PR toplama ve persist.
- **integration-core** `PullRequestResponse`: Reviews, `hasConflicts` vb. alanların taşındığı ortak DTO.
- Genel entegrasyon felsefesi: `be-macro-docs/architecture/source_code_integration_philosophy.md`.
