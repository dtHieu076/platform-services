/**
 * Palette cho chart metrics. Chỉ dùng trong context data-visualization
 * (ngoại lệ DESIGN_SYSTEM.md section 17) — không áp dụng cho UI thường.
 */

export const CHART_PALETTE = {
  /** Màu chính (throughput, line chính) — indigo. */
  primary: '#4f46e5',
  /** Màu area fill dưới đường chính. */
  primarySoft: 'rgba(79, 70, 229, 0.12)',

  /** Success — xanh lá. */
  success: '#059669',
  successSoft: 'rgba(5, 150, 105, 0.12)',

  /** Failure — đỏ. */
  danger: '#dc2626',
  dangerSoft: 'rgba(220, 38, 38, 0.12)',

  /** Warning — vàng cam. */
  warning: '#d97706',
  warningSoft: 'rgba(217, 119, 6, 0.12)',

  /** Neutral line (grid, baseline). */
  grid: '#e5e7eb',
  axis: '#9ca3af',
  text: '#6b7280',
} as const;

/**
 * Màu cho percentile lines theo thứ tự p50 < p95 < p99.
 * p50 xanh, p95 vàng, p99 đỏ — đọc theo mức độ "nghiêm trọng".
 */
export const PERCENTILE_COLORS = {
  p50: CHART_PALETTE.success,
  p95: CHART_PALETTE.warning,
  p99: CHART_PALETTE.danger,
} as const;

/**
 * Palette cho nhiều series (dùng khi breakdown theo topic).
 * 8 màu đủ phân biệt, đồng bộ hue với palette của service-topology.
 */
export const SERIES_PALETTE: readonly string[] = [
  '#4f46e5', // indigo
  '#0891b2', // cyan
  '#059669', // emerald
  '#d97706', // amber
  '#dc2626', // red
  '#7c3aed', // violet
  '#db2777', // pink
  '#65a30d', // lime
];

export function seriesColor(index: number): string {
  if (index < 0) return SERIES_PALETTE[0];
  return SERIES_PALETTE[index % SERIES_PALETTE.length];
}
