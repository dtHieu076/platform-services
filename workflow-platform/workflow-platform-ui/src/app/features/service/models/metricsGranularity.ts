/**
 * Độ chi tiết của metrics khi truy vấn theo range.
 * - hour : range ngắn (≤ 48h), backend rollup từ service_metrics_hourly
 * - day  : range trung bình (≤ 90 ngày)
 * - week : range dài (≤ 365 ngày), backend rollup từ daily
 * - month: range rất dài (> 365 ngày), backend rollup từ daily
 */
export type MetricsGranularity = 'hour' | 'day' | 'week' | 'month';

/**
 * Giá trị "auto" cho phép backend tự chọn granularity theo độ dài range.
 * FE gửi 'auto' → BE resolve → response trả về granularity thực tế đã dùng.
 */
export type MetricsGranularityInput = MetricsGranularity | 'auto';

/** Preset khoảng thời gian trên UI range picker. */
export type MetricsPreset = 'today' | '7d' | '30d' | '90d' | 'ytd' | 'custom';

export const METRICS_PRESETS: readonly MetricsPreset[] = ['today', '7d', '30d', '90d', 'ytd', 'custom'] as const;

export function isMetricsPreset(value: unknown): value is MetricsPreset {
  return typeof value === 'string' && (METRICS_PRESETS as readonly string[]).includes(value);
}
