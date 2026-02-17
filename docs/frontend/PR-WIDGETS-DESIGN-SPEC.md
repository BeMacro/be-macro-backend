# PR Tab Widget'ları - Tasarim Spesifikasyonu

## Renk Paleti Ozeti

### Health Status Renkleri

| Status | Main | Background | Text | Kullanim |
|--------|------|------------|------|----------|
| EXCELLENT | `#10B981` | `#ECFDF5` | `#065F46` | Review Quality Score > 85 |
| GOOD | `#22C55E` | `#F0FDF4` | `#166534` | Metrikler hedefte |
| WARNING | `#F59E0B` | `#FFFBEB` | `#92400E` | Dikkat gerektiren durumlar |
| CRITICAL | `#EF4444` | `#FEF2F2` | `#991B1B` | Acil aksiyon gerekli |
| UNKNOWN | `#6B7280` | `#F9FAFB` | `#374151` | Veri yok |

### Trend Renkleri

| Senaryo | Artis | Dusus | Sabit |
|---------|-------|-------|-------|
| Higher is Better (First Pass Rate) | `#22C55E` (iyi) | `#EF4444` (kotu) | `#6B7280` |
| Lower is Better (Cycle Time) | `#EF4444` (kotu) | `#22C55E` (iyi) | `#6B7280` |

---

## PR Health Tab

### 1. Cycle Time Chart (Stacked Bar)

```
Fazlar ve Renkleri:
├── Pickup:  #3B82F6 (Blue)   - Bekleme suresi
├── Review:  #8B5CF6 (Violet) - Inceleme suresi
└── Merge:   #10B981 (Green)  - Merge suresi

Benchmark Cizgileri:
├── Elite (<26h): #22C55E kesikli
└── Good (<72h):  #F59E0B kesikli
```

### 2. PR Size Distribution (Donut)

```
Boyut Kategorileri:
├── Small (0-100):     #22C55E (Green)  - Ideal
├── Medium (100-400):  #3B82F6 (Blue)   - Kabul edilebilir
├── Large (400-1000):  #F59E0B (Amber)  - Buyuk
└── XLarge (1000+):    #EF4444 (Red)    - Cok buyuk

Center: Oversized % gosterilir
```

### 3. PR Activity Trend (Line Chart)

```
Cizgiler:
├── Opened:  #3B82F6 (Blue)
├── Merged:  #22C55E (Green)
└── Closed:  #EF4444 (Red)
```

### 4. Open PRs Summary (Scorecard)

```
Degerler:
├── Toplam PR:     #111827 (buyuk font)
├── Aging (<7d):   #22C55E
├── Aging (7-14d): #F59E0B
└── Aging (>14d):  #EF4444

Trend ok:
├── Azalma: #22C55E (iyi)
└── Artis:  #EF4444 (kotu)
```

---

## Review Quality Tab

### 1. Review Participation (Scorecard)

```
Metrikler:
├── Avg Reviewers/PR: #3B82F6
├── Coverage %:       Health status'a gore
└── Unreviewed Count: #EF4444 (kritik ise)
```

### 2. First Pass Distribution (Donut)

```
Kategoriler:
├── First Pass Approved: #22C55E (Green)
├── Changes Requested:   #F59E0B (Amber)
└── No Review:           #9CA3AF (Gray)

Target: >80% first pass
```

### 3. Reviewer Workload (Bar Chart)

```
Bar Renkleri (rotasyonlu):
#3B82F6, #8B5CF6, #EC4899, #F59E0B, #10B981...

Gini Indicator:
├── Balanced (<0.3):   #22C55E
├── Moderate (0.3-0.5): #F59E0B
└── Unbalanced (>0.5): #EF4444
```

### 4. Turnaround Trend (Line Chart)

```
Cizgiler:
├── Pickup Time: #3B82F6 (Blue)
├── Review Time: #8B5CF6 (Violet)
└── Total Time:  #6366F1 (Indigo)

Benchmark Zones:
├── Elite zone: rgba(34, 197, 94, 0.15)
├── Good zone:  rgba(245, 158, 11, 0.15)
└── Poor zone:  rgba(239, 68, 68, 0.15)
```

### 5. Comment Summary (Scorecard)

```
Yorum Tipleri:
├── Substantive: #22C55E
├── Question:    #3B82F6
├── Suggestion:  #8B5CF6
└── Nitpick:     #F59E0B
```

### 6. Review Quality Score (Gauge)

```
Gauge Arc:
├── 85-100: #10B981 (Excellent)
├── 70-84:  #22C55E (Good)
├── 50-69:  #F59E0B (Warning)
└── 0-49:   #EF4444 (Poor)

Component Colors:
├── Participation: #3B82F6
├── Turnaround:    #8B5CF6
├── First Pass:    #22C55E
└── Comment Depth: #F59E0B
```

---

## Team Collaboration Tab

### 1. Collaboration Network (Network Graph)

```
Nodes:
├── Default:      #3B82F6 (Blue)
├── Highlighted:  #8B5CF6 (Violet)
├── Isolated:     #9CA3AF (Gray)
└── High Activity: #22C55E (Green)

Edges:
├── Default:       #CBD5E1
├── Bidirectional: #8B5CF6 (kalin)
├── Strong (>5):   #3B82F6
└── Weak:          #E2E8F0

Node Size: PR count'a oranli (20-60px)
Edge Width: Review count'a oranli (1-6px)
```

### 2. Cross-Team Reviews (Donut)

```
Kategoriler:
├── Cross-Team: #8B5CF6 (Violet)
├── Same Team:  #3B82F6 (Blue)
└── No Review:  #9CA3AF (Gray)

Health Indicator:
├── >20%:  #22C55E (Good)
├── 10-20%: #F59E0B (Warning)
└── <10%:  #EF4444 (Critical)
```

### 3. Knowledge Distribution (Gauge)

```
Gauge Arc:
├── 70-100: #22C55E (Saglikli)
├── 50-69:  #F59E0B (Dikkat)
└── 0-49:   #EF4444 (Risk)

Risk Type Badges:
├── Knowledge Island: #EF4444 + "island" ikonu
├── Low Ownership:    #F59E0B + "warning" ikonu
└── Orphaned:         #6B7280 + "ghost" ikonu
```

### 4. Top Collaborators (Leaderboard)

```
Rank Badges:
├── #1: #F59E0B (Gold)
├── #2: #9CA3AF (Silver)
├── #3: #D97706 (Bronze)
└── 4+: #6B7280

Collaboration Type:
├── Mutual (two-way): #22C55E + "double-arrow"
└── One-way:          #3B82F6 + "arrow"

Table:
├── Header: #F9FAFB
├── Row Even: #FFFFFF
├── Row Odd: #F9FAFB
└── Hover: #F3F4F6
```

---

## Genel UI Standartlari

### Typography

```
Font: Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto
├── Widget Title:    14px, 600 weight, #111827
├── Metric Value:    32px, 700 weight, #111827
├── Label:           12px, 400 weight, #6B7280
├── Chart Axis:      11px, 400 weight, #6B7280
└── Tooltip:         12px, #FFFFFF on #1F2937
```

### Widget Card

```css
.widget-card {
  background: #FFFFFF;
  border: 1px solid #E5E7EB;
  border-radius: 12px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
  padding: 20px;
}
```

### Tooltip

```css
.chart-tooltip {
  background: #1F2937;
  color: #FFFFFF;
  border-radius: 8px;
  padding: 8px 12px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
}
```

### Loading State

```css
.skeleton {
  background: linear-gradient(90deg, #E5E7EB 0%, #F3F4F6 50%, #E5E7EB 100%);
  animation: shimmer 1.5s infinite;
}
```

---

## Benchmark Degerleri (Quick Reference)

| Metrik | Elite | Good | Warning |
|--------|-------|------|---------|
| Cycle Time | <26h | <72h | >72h |
| Pickup Time | <8h | <24h | >24h |
| First Pass Rate | >80% | >60% | <60% |
| Avg Reviewers/PR | >2 | >1 | <1 |
| Cross-Team Rate | >20% | >10% | <10% |
| Bus Factor | >2.0 | >1.5 | <1.5 |
| Oversized PRs | <15% | <25% | >25% |
| Network Density | >0.5 | >0.3 | <0.3 |

---

## Dosya Referansi

Detayli TypeScript renk paleti:
`docs/frontend/pr-widgets-color-palette.ts`
