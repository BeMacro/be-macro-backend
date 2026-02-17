/**
 * PR Tab Widget'ları - Renk Paleti ve Tasarım Spesifikasyonu
 *
 * Bu dosya tüm PR sub-tab'larındaki widget'lar için renk paletlerini tanımlar.
 * Sub-tabs: PR Health, Review Quality, Team Collaboration
 *
 * @version 1.0.0
 * @author BeMacro Product Team
 */

// =============================================================================
// TEMEL RENK PALETİ (Base Colors)
// =============================================================================

export const BaseColors = {
  // Primary Brand Colors
  primary: {
    50: '#E8F5E9',
    100: '#C8E6C9',
    200: '#A5D6A7',
    300: '#81C784',
    400: '#66BB6A',
    500: '#4CAF50',  // Primary
    600: '#43A047',
    700: '#388E3C',
    800: '#2E7D32',
    900: '#1B5E20',
  },

  // Neutral Colors
  neutral: {
    50: '#FAFAFA',
    100: '#F5F5F5',
    200: '#EEEEEE',
    300: '#E0E0E0',
    400: '#BDBDBD',
    500: '#9E9E9E',
    600: '#757575',
    700: '#616161',
    800: '#424242',
    900: '#212121',
  },

  // Background
  background: {
    default: '#FFFFFF',
    paper: '#F8FAFC',
    elevated: '#FFFFFF',
    dark: '#1E293B',
  },
} as const;


// =============================================================================
// SAĞLIK DURUMU RENKLERİ (Health Status Colors)
// =============================================================================

/**
 * Widget'lardaki healthStatus alanı için renk eşleştirmesi
 * Kullanım: healthStatus === 'GOOD' ? HealthStatusColors.good.main : ...
 */
export const HealthStatusColors = {
  // EXCELLENT / GOOD - Yeşil tonları
  excellent: {
    main: '#10B981',      // Emerald 500
    light: '#D1FAE5',     // Emerald 100
    dark: '#047857',      // Emerald 700
    text: '#065F46',      // Emerald 800
    background: '#ECFDF5', // Emerald 50
  },

  good: {
    main: '#22C55E',      // Green 500
    light: '#BBF7D0',     // Green 200
    dark: '#16A34A',      // Green 600
    text: '#166534',      // Green 800
    background: '#F0FDF4', // Green 50
  },

  // WARNING - Sarı/Turuncu tonları
  warning: {
    main: '#F59E0B',      // Amber 500
    light: '#FDE68A',     // Amber 200
    dark: '#D97706',      // Amber 600
    text: '#92400E',      // Amber 800
    background: '#FFFBEB', // Amber 50
  },

  // CRITICAL - Kırmızı tonları
  critical: {
    main: '#EF4444',      // Red 500
    light: '#FECACA',     // Red 200
    dark: '#DC2626',      // Red 600
    text: '#991B1B',      // Red 800
    background: '#FEF2F2', // Red 50
  },

  // NEEDS_WORK - Turuncu (Warning'den biraz farklı)
  needsWork: {
    main: '#F97316',      // Orange 500
    light: '#FED7AA',     // Orange 200
    dark: '#EA580C',      // Orange 600
    text: '#9A3412',      // Orange 800
    background: '#FFF7ED', // Orange 50
  },

  // UNKNOWN - Gri tonları
  unknown: {
    main: '#6B7280',      // Gray 500
    light: '#E5E7EB',     // Gray 200
    dark: '#4B5563',      // Gray 600
    text: '#374151',      // Gray 700
    background: '#F9FAFB', // Gray 50
  },
} as const;

// Type-safe mapping function
export const getHealthStatusColor = (status: string) => {
  const colorMap: Record<string, typeof HealthStatusColors.good> = {
    'EXCELLENT': HealthStatusColors.excellent,
    'GOOD': HealthStatusColors.good,
    'WARNING': HealthStatusColors.warning,
    'CRITICAL': HealthStatusColors.critical,
    'NEEDS_WORK': HealthStatusColors.needsWork,
    'UNKNOWN': HealthStatusColors.unknown,
  };
  return colorMap[status] || HealthStatusColors.unknown;
};


// =============================================================================
// TREND YÖN RENKLERİ (Trend Direction Colors)
// =============================================================================

/**
 * TrendDirection enum'u için renk eşleştirmesi
 * Not: INCREASED/DECREASED bağlama göre iyi veya kötü olabilir
 */
export const TrendColors = {
  // INCREASED - Genel olarak yukarı yön (bağlama göre renk değişir)
  increased: {
    positive: '#22C55E',  // Yeşil (örn: First Pass Rate arttı)
    negative: '#EF4444',  // Kırmızı (örn: Cycle Time arttı)
    neutral: '#3B82F6',   // Mavi (nötr artış)
  },

  // DECREASED - Genel olarak aşağı yön
  decreased: {
    positive: '#22C55E',  // Yeşil (örn: Cycle Time düştü)
    negative: '#EF4444',  // Kırmızı (örn: Review Coverage düştü)
    neutral: '#3B82F6',   // Mavi (nötr düşüş)
  },

  // STABLE - Sabit kaldı
  stable: {
    main: '#6B7280',      // Gray 500
    light: '#9CA3AF',     // Gray 400
  },

  // Arrow/Icon colors
  arrow: {
    up: '#22C55E',
    down: '#EF4444',
    flat: '#6B7280',
  },
} as const;

/**
 * Metriğe göre trend rengini belirle
 * @param direction - TrendDirection (INCREASED, DECREASED, STABLE)
 * @param metricType - Metrik tipi (lowerIsBetter metriklerde artış kötüdür)
 */
export const getTrendColor = (
  direction: 'INCREASED' | 'DECREASED' | 'STABLE',
  lowerIsBetter: boolean = false
): string => {
  if (direction === 'STABLE') return TrendColors.stable.main;

  const isIncrease = direction === 'INCREASED';

  // lowerIsBetter metriklerde (örn: Cycle Time):
  // - Artış kötü (kırmızı), Düşüş iyi (yeşil)
  if (lowerIsBetter) {
    return isIncrease ? TrendColors.increased.negative : TrendColors.decreased.positive;
  }

  // higherIsBetter metriklerde (örn: First Pass Rate):
  // - Artış iyi (yeşil), Düşüş kötü (kırmızı)
  return isIncrease ? TrendColors.increased.positive : TrendColors.decreased.negative;
};


// =============================================================================
// PR HEALTH TAB - CHART RENKLERİ
// =============================================================================

/**
 * PR Cycle Time Chart - Stacked Bar
 * Fazlar: Pickup → Review → Merge
 */
export const CycleTimePhaseColors = {
  pickup: {
    main: '#3B82F6',      // Blue 500 - Bekleme süresi
    light: '#93C5FD',     // Blue 300
    dark: '#1D4ED8',      // Blue 700
  },
  review: {
    main: '#8B5CF6',      // Violet 500 - İnceleme süresi
    light: '#C4B5FD',     // Violet 300
    dark: '#6D28D9',      // Violet 700
  },
  merge: {
    main: '#10B981',      // Emerald 500 - Merge süresi
    light: '#6EE7B7',     // Emerald 300
    dark: '#047857',      // Emerald 700
  },

  // Benchmark çizgileri
  benchmarks: {
    elite: '#22C55E',     // Yeşil kesikli çizgi
    good: '#F59E0B',      // Sarı kesikli çizgi
  },
} as const;

/**
 * PR Size Distribution Chart - Donut
 * Boyutlar: Small → Medium → Large → XLarge
 */
export const PrSizeColors = {
  small: {
    main: '#22C55E',      // Green 500 - En iyi
    light: '#86EFAC',     // Green 300
    label: 'XS/S (0-100 lines)',
  },
  medium: {
    main: '#3B82F6',      // Blue 500 - Kabul edilebilir
    light: '#93C5FD',     // Blue 300
    label: 'M (100-400 lines)',
  },
  large: {
    main: '#F59E0B',      // Amber 500 - Dikkatli ol
    light: '#FCD34D',     // Amber 300
    label: 'L (400-1000 lines)',
  },
  xlarge: {
    main: '#EF4444',      // Red 500 - Çok büyük
    light: '#FCA5A5',     // Red 300
    label: 'XL (1000+ lines)',
  },

  // Donut center text
  centerText: {
    label: '#6B7280',     // Gray 500
    value: '#111827',     // Gray 900
  },
} as const;

/**
 * PR Activity Trend Chart - Line Chart
 */
export const PrActivityColors = {
  opened: {
    main: '#3B82F6',      // Blue - Açılan PR'lar
    fill: 'rgba(59, 130, 246, 0.1)',
  },
  merged: {
    main: '#22C55E',      // Green - Merge edilen PR'lar
    fill: 'rgba(34, 197, 94, 0.1)',
  },
  closed: {
    main: '#EF4444',      // Red - Kapatılan (merge edilmeden)
    fill: 'rgba(239, 68, 68, 0.1)',
  },

  // Grid ve axis
  grid: '#E5E7EB',        // Gray 200
  axis: '#9CA3AF',        // Gray 400
  tooltip: {
    background: '#1F2937', // Gray 800
    text: '#FFFFFF',
  },
} as const;


// =============================================================================
// REVIEW QUALITY TAB - CHART RENKLERİ
// =============================================================================

/**
 * First Pass Approval Distribution - Donut
 */
export const FirstPassColors = {
  approved: {
    main: '#22C55E',      // Green - İlk seferde onay
    light: '#86EFAC',
    label: 'First Pass Approved',
  },
  changesRequested: {
    main: '#F59E0B',      // Amber - Değişiklik istendi
    light: '#FCD34D',
    label: 'Changes Requested',
  },
  noReview: {
    main: '#9CA3AF',      // Gray - Review yok
    light: '#D1D5DB',
    label: 'No Review',
  },
} as const;

/**
 * Reviewer Workload Distribution - Bar Chart
 */
export const WorkloadColors = {
  // Reviewer bar renkleri (Gini coefficient'e göre)
  balanced: '#22C55E',    // Dengeli dağılım
  moderate: '#F59E0B',    // Orta dengesizlik
  unbalanced: '#EF4444',  // Dengesiz dağılım

  // Individual bars
  bars: [
    '#3B82F6',  // Blue
    '#8B5CF6',  // Violet
    '#EC4899',  // Pink
    '#F59E0B',  // Amber
    '#10B981',  // Emerald
    '#6366F1',  // Indigo
    '#14B8A6',  // Teal
    '#F97316',  // Orange
  ],

  // Benchmark line
  benchmark: {
    line: '#6B7280',
    label: '#4B5563',
  },
} as const;

/**
 * Review Turnaround Trend - Line Chart
 */
export const TurnaroundColors = {
  pickupTime: {
    main: '#3B82F6',      // Blue - Pickup süresi
    fill: 'rgba(59, 130, 246, 0.1)',
  },
  reviewTime: {
    main: '#8B5CF6',      // Violet - Review süresi
    fill: 'rgba(139, 92, 246, 0.1)',
  },
  totalTime: {
    main: '#6366F1',      // Indigo - Toplam süre
    fill: 'rgba(99, 102, 241, 0.1)',
  },

  // Benchmark bands
  benchmarkBands: {
    elite: 'rgba(34, 197, 94, 0.15)',   // Green zone
    good: 'rgba(245, 158, 11, 0.15)',   // Yellow zone
    poor: 'rgba(239, 68, 68, 0.15)',    // Red zone
  },
} as const;

/**
 * Review Quality Score - Gauge
 */
export const QualityScoreColors = {
  // Gauge arc segments
  gauge: {
    excellent: '#10B981', // 85-100: Emerald
    good: '#22C55E',      // 70-84: Green
    warning: '#F59E0B',   // 50-69: Amber
    poor: '#EF4444',      // 0-49: Red
  },

  // Score display
  score: {
    text: '#111827',      // Gray 900
    label: '#6B7280',     // Gray 500
  },

  // Component scores (radar chart veya bar)
  components: {
    participation: '#3B82F6',   // Blue
    turnaround: '#8B5CF6',      // Violet
    firstPass: '#22C55E',       // Green
    commentDepth: '#F59E0B',    // Amber
  },

  // Gauge background
  background: '#E5E7EB',  // Gray 200
  needle: '#1F2937',      // Gray 800
} as const;

/**
 * Comment Activity Summary - Scorecard
 */
export const CommentColors = {
  substantive: '#22C55E',  // Anlamlı yorumlar
  nitpick: '#F59E0B',      // Nitpick yorumlar
  question: '#3B82F6',     // Sorular
  suggestion: '#8B5CF6',   // Öneriler
} as const;


// =============================================================================
// TEAM COLLABORATION TAB - CHART RENKLERİ
// =============================================================================

/**
 * Cross-Team Review Rate - Donut
 */
export const CrossTeamColors = {
  crossTeam: {
    main: '#8B5CF6',      // Violet - Takım dışı review
    light: '#C4B5FD',
    label: 'Cross-Team Reviews',
  },
  sameTeam: {
    main: '#3B82F6',      // Blue - Aynı takım review
    light: '#93C5FD',
    label: 'Same Team Reviews',
  },
  noReview: {
    main: '#9CA3AF',      // Gray - Review yok
    light: '#D1D5DB',
    label: 'No Review',
  },

  // Benchmark indicator
  benchmark: {
    good: '#22C55E',      // > 20%
    warning: '#F59E0B',   // 10-20%
    critical: '#EF4444',  // < 10%
  },
} as const;

/**
 * Collaboration Network - Network Graph
 */
export const NetworkColors = {
  // Nodes
  nodes: {
    default: '#3B82F6',       // Blue - Normal contributor
    highlighted: '#8B5CF6',   // Violet - Seçili/hover
    isolated: '#9CA3AF',      // Gray - İzole (bağlantısız)
    highActivity: '#22C55E',  // Green - Yüksek aktivite
  },

  // Node size scale
  nodeSize: {
    min: 20,
    max: 60,
    // Size = min + (prCount / maxPrCount) * (max - min)
  },

  // Edges
  edges: {
    default: '#CBD5E1',       // Slate 300 - Normal bağlantı
    bidirectional: '#8B5CF6', // Violet - Karşılıklı
    strong: '#3B82F6',        // Blue - Güçlü bağlantı (>5 reviews)
    weak: '#E2E8F0',          // Slate 200 - Zayıf bağlantı
  },

  // Edge width scale
  edgeWidth: {
    min: 1,
    max: 6,
    // Width = min + (weight / maxWeight) * (max - min)
  },

  // Labels
  labels: {
    name: '#374151',          // Gray 700
    stats: '#6B7280',         // Gray 500
  },

  // Background
  background: '#FAFAFA',
} as const;

/**
 * Knowledge Distribution - Gauge + Risk List
 */
export const KnowledgeColors = {
  // Gauge arc
  gauge: {
    good: '#22C55E',      // 70-100: Sağlıklı dağılım
    warning: '#F59E0B',   // 50-69: Dikkatli ol
    critical: '#EF4444',  // 0-49: Risk yüksek
  },

  // Risk file indicators
  riskTypes: {
    knowledgeIsland: {
      main: '#EF4444',    // Red - Tek kişi >80% sahip
      icon: '🏝️',
      label: 'Knowledge Island',
    },
    lowOwnership: {
      main: '#F59E0B',    // Amber - Net sahip yok
      icon: '⚠️',
      label: 'Low Ownership',
    },
    orphaned: {
      main: '#6B7280',    // Gray - İnaktif sahip
      icon: '👻',
      label: 'Orphaned',
    },
  },

  // Contributor distribution bar
  contributors: {
    single: '#EF4444',     // Tek contributor - kötü
    few: '#F59E0B',        // 2-3 contributor - dikkat
    healthy: '#22C55E',    // 4+ contributor - iyi
  },

  // Benchmark
  benchmark: {
    line: '#3B82F6',
    label: 'Target: 2.0 contributors/file',
  },
} as const;

/**
 * Top Collaborators - Leaderboard Table
 */
export const LeaderboardColors = {
  // Rank badges
  ranks: {
    gold: '#F59E0B',      // 1. sıra
    silver: '#9CA3AF',    // 2. sıra
    bronze: '#D97706',    // 3. sıra
    default: '#6B7280',   // 4+ sıra
  },

  // Collaboration type indicators
  collaborationType: {
    mutual: {
      main: '#22C55E',    // Karşılıklı işbirliği
      badge: '↔️',
      label: 'Mutual',
    },
    oneWay: {
      main: '#3B82F6',    // Tek yönlü
      badge: '→',
      label: 'One-way',
    },
  },

  // Score stars
  stars: {
    filled: '#F59E0B',    // Amber
    empty: '#E5E7EB',     // Gray 200
  },

  // Table
  table: {
    header: '#F9FAFB',    // Gray 50
    rowEven: '#FFFFFF',
    rowOdd: '#F9FAFB',
    border: '#E5E7EB',    // Gray 200
    hover: '#F3F4F6',     // Gray 100
  },
} as const;


// =============================================================================
// ORTAK CHART STILLERI
// =============================================================================

export const ChartCommonStyles = {
  // Font
  fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif",

  // Title
  title: {
    color: '#111827',     // Gray 900
    fontSize: 16,
    fontWeight: 600,
  },

  // Subtitle
  subtitle: {
    color: '#6B7280',     // Gray 500
    fontSize: 12,
    fontWeight: 400,
  },

  // Axis
  axis: {
    line: '#E5E7EB',      // Gray 200
    tick: '#9CA3AF',      // Gray 400
    label: '#6B7280',     // Gray 500
    fontSize: 11,
  },

  // Grid
  grid: {
    line: '#F3F4F6',      // Gray 100
    dashArray: '4,4',
  },

  // Legend
  legend: {
    text: '#374151',      // Gray 700
    fontSize: 12,
  },

  // Tooltip
  tooltip: {
    background: '#1F2937', // Gray 800
    text: '#FFFFFF',
    border: 'none',
    borderRadius: 8,
    boxShadow: '0 4px 6px -1px rgba(0, 0, 0, 0.1)',
  },

  // Animation
  animation: {
    duration: 300,
    easing: 'ease-out',
  },
} as const;


// =============================================================================
// WIDGET CARD STILLERI
// =============================================================================

export const WidgetCardStyles = {
  // Card container
  card: {
    background: '#FFFFFF',
    border: '1px solid #E5E7EB',
    borderRadius: 12,
    boxShadow: '0 1px 3px rgba(0, 0, 0, 0.1)',
    padding: 20,
  },

  // Header
  header: {
    title: {
      color: '#111827',
      fontSize: 14,
      fontWeight: 600,
    },
    icon: {
      size: 20,
      color: '#6B7280',
    },
  },

  // Scorecard specific
  scorecard: {
    value: {
      color: '#111827',
      fontSize: 32,
      fontWeight: 700,
    },
    label: {
      color: '#6B7280',
      fontSize: 12,
    },
    change: {
      positive: '#22C55E',
      negative: '#EF4444',
      neutral: '#6B7280',
      fontSize: 12,
    },
  },

  // Gauge specific
  gauge: {
    valueSize: 48,
    labelSize: 14,
    arcWidth: 20,
  },

  // States
  states: {
    loading: {
      skeleton: '#E5E7EB',
      shimmer: 'linear-gradient(90deg, #E5E7EB 0%, #F3F4F6 50%, #E5E7EB 100%)',
    },
    error: {
      background: '#FEF2F2',
      border: '#FECACA',
      text: '#991B1B',
    },
    empty: {
      icon: '#D1D5DB',
      text: '#9CA3AF',
    },
  },
} as const;


// =============================================================================
// BENCHMARK GÖSTERGE RENKLERİ
// =============================================================================

export const BenchmarkIndicators = {
  // Performance levels
  elite: {
    color: '#22C55E',
    badge: '#D1FAE5',
    label: 'Elite',
  },
  good: {
    color: '#3B82F6',
    badge: '#DBEAFE',
    label: 'Good',
  },
  needsImprovement: {
    color: '#F59E0B',
    badge: '#FEF3C7',
    label: 'Needs Improvement',
  },
  poor: {
    color: '#EF4444',
    badge: '#FEE2E2',
    label: 'Poor',
  },

  // Threshold lines on charts
  thresholdLine: {
    elite: {
      color: '#22C55E',
      dashArray: '8,4',
      width: 2,
    },
    good: {
      color: '#3B82F6',
      dashArray: '4,4',
      width: 1.5,
    },
    warning: {
      color: '#F59E0B',
      dashArray: '4,4',
      width: 1.5,
    },
  },
} as const;


// =============================================================================
// KARANLK TEMA (Dark Mode) - Opsiyonel
// =============================================================================

export const DarkModeColors = {
  background: {
    default: '#0F172A',   // Slate 900
    paper: '#1E293B',     // Slate 800
    elevated: '#334155',  // Slate 700
  },

  text: {
    primary: '#F8FAFC',   // Slate 50
    secondary: '#94A3B8', // Slate 400
    disabled: '#64748B',  // Slate 500
  },

  border: '#334155',      // Slate 700

  // Health status (aynı renkler, hafif ayarlama)
  health: {
    good: '#34D399',      // Emerald 400
    warning: '#FBBF24',   // Amber 400
    critical: '#F87171',  // Red 400
    unknown: '#94A3B8',   // Slate 400
  },

  // Chart colors (daha parlak tonlar)
  chart: {
    grid: '#334155',
    axis: '#64748B',
  },
} as const;


// =============================================================================
// KULLANIM ÖRNEKLERİ
// =============================================================================

/**
 * Örnek 1: Health status badge
 *
 * const StatusBadge = ({ status }: { status: string }) => {
 *   const colors = getHealthStatusColor(status);
 *   return (
 *     <span style={{
 *       backgroundColor: colors.background,
 *       color: colors.text,
 *       padding: '4px 8px',
 *       borderRadius: 4,
 *     }}>
 *       {status}
 *     </span>
 *   );
 * };
 */

/**
 * Örnek 2: Cycle Time Chart config
 *
 * const cycleTimeChartConfig = {
 *   type: 'bar',
 *   data: {
 *     datasets: [
 *       { label: 'Pickup', backgroundColor: CycleTimePhaseColors.pickup.main },
 *       { label: 'Review', backgroundColor: CycleTimePhaseColors.review.main },
 *       { label: 'Merge', backgroundColor: CycleTimePhaseColors.merge.main },
 *     ]
 *   }
 * };
 */

/**
 * Örnek 3: Trend indicator
 *
 * const TrendIndicator = ({ direction, lowerIsBetter }) => {
 *   const color = getTrendColor(direction, lowerIsBetter);
 *   const arrow = direction === 'INCREASED' ? '↑' : direction === 'DECREASED' ? '↓' : '→';
 *   return <span style={{ color }}>{arrow}</span>;
 * };
 */

/**
 * Örnek 4: Knowledge Distribution gauge
 *
 * const getGaugeColor = (score: number) => {
 *   if (score >= 70) return KnowledgeColors.gauge.good;
 *   if (score >= 50) return KnowledgeColors.gauge.warning;
 *   return KnowledgeColors.gauge.critical;
 * };
 */
