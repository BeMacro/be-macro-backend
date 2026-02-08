# Work Type Sınıflandırma Kriteri

Churn, Help Others, New Work ve Refactor sınıflandırması **tek bir zaman penceresine** (örn. 21 gün – `churnThresholdDays`) göre yapılır.

## Temel kural

- **Zaman penceresi**: Örn. 21 gün (`churnThresholdDays`). Satırın **son değişiklik tarihi** (blame) ile **mevcut commit tarihi** arasındaki gün farkı bu değerle karşılaştırılır.

### 1. Son değişiklik 21 gün İÇİNDE (≤ threshold)

- **Kendi kodu**: Blame yazarı = commit yazarı → **CHURN** (kendi kodunda revizyon).
- **Başkasının kodu**: Blame yazarı ≠ commit yazarı → **HELP OTHERS** (başkasına yardım).

### 2. Son değişiklik 21 günün DIŞINDA (> threshold) veya satır yeni

- **Kod yeni yazıldı**: Satır parent commit’te yoktu (yeni satır) → **NEW WORK**.
- **Kod zaten vardı**: Satır değiştirildi ama son dokunuş 21 günden eski → **REFACTOR**.

## Özet tablo

| Satır tipi | Son değişiklik | Yazar | Work type    |
|------------|----------------|-------|--------------|
| NEW        | -              | -     | NEW_WORK     |
| MODIFIED   | ≤ threshold    | Aynı  | CHURN        |
| MODIFIED   | ≤ threshold    | Farklı| HELP_OTHERS  |
| MODIFIED   | > threshold    | -     | REFACTOR     |

Hesaplama: `CommitMetricsCalculator`, `ChangedLine.daysSincePreviousModification()`, `ChangedLine.isChurn()` / `isHelpOthers()`.
