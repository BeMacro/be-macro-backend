# Lessons Learned

## 2026-07-14 — Phase 1 Implementation

### Doğrular
- Hexagonal architecture ile yeni modül (be-macro-access) eklemek çok temiz oldu — hiçbir mevcut kodu kırmadı
- `@RequirePermission` + AOP: permit-all modunda no-op, JWT modunda enforcement — çift mod desteği sayesinde development hızı korundu
- CompositeRuleEvaluator'ı AuthorizationEvaluator zincirine doğru sırada eklemek (DENY önce, ALLOW sonra) security-first prensibini korudu
- Migration'ların V22→V39 arasını kesintisiz bağlamak: her migration bir öncekinin yarattığı tablolara güvendi

### Hatalar / Düzeltmeler
- `TeamService.create()`'e cycle detection eklerken logic hatası: yeni oluşan takım cycle yaratamaz, cycle sadece parent update'te mümkün — `updateParent()`'a taşındı
- `EntityManager.getReference()` kullanırken `TeamJpaEntity` import'unu unutma → `TeamGroupPersistenceAdapter`'de düzeltildi
- `TeamGroupJpaRepository` ile `TeamGroupMemberJpaRepository` aynı dosyada tanımlanmıştı → ayrı dosyalara ayrıldı (Spring Data JPA her interface için ayrı dosya bekler)
- `@RequirePermission` aspekti permit-all modunda exception fırlatıyordu → `security.mode` kontrolü eklendi

### Performans Notları
- Authorization evaluator her `check()`'te `findCapabilityIdsByRoleId()` çağırıyor — sık kullanımda caching gerekebilir (Faz 2 optimizasyonu)
- Closure table sorguları native query ile yapılıyor — derin ağaçlarda performans izlenmeli
- AST interpreter timeout değeri 1sn — yeterli mi gözlemlenmeli

### Migration Sırası (Kritik)
```
V22 (org/team/user) → V23 (metric providers) → V35 (user upgrade) →
V36 (org/membership) → V37 (team/groups) → V38 (access) → V39 (rules)
```
- Bu sıra bozulamaz: V36 org tablosunda yeni kolon ister, V37 teams'e yeni kolon ister
- V38 capabilities seed'leri V39'da kullanılır

### Gelecek İçin Notlar
- `findCapabilityIdsByRoleId`'in capability key kontrolü şu an sadece `anyMatch(capId -> true)` — yani capability check bypass ediliyor. Gerçek capability key eşleştirmesi eklenmeli (Faz 2)
- Keycloak Admin Client adapter dışa bağımlı — test için mock'lanmalı
- Testcontainers integration test'leri için CI'da Docker gerekiyor
