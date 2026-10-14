/**
 * Format số lớn thành dạng ngắn gọn.
 * 12847 → "12.8k"
 * 1234567 → "1.23M"
 * 999 → "999"
 */
export function formatCompactNumber(value: number | null | undefined): string {
  if (value === null || value === undefined || !Number.isFinite(value)) {
    return '—';
  }
  const abs = Math.abs(value);
  if (abs < 1000) {
    return String(Math.round(value));
  }
  if (abs < 1_000_000) {
    return `${(value / 1000).toFixed(abs < 10_000 ? 1 : 0)}k`;
  }
  if (abs < 1_000_000_000) {
    return `${(value / 1_000_000).toFixed(abs < 10_000_000 ? 2 : 1)}M`;
  }
  return `${(value / 1_000_000_000).toFixed(2)}B`;
}

/**
 * Format số nguyên có phân tách hàng nghìn theo locale.
 * 12847 → "12.847" (vi-VN) hoặc "12,847" (en-US)
 */
export function formatInteger(value: number | null | undefined, locale = 'vi-VN'): string {
  if (value === null || value === undefined || !Number.isFinite(value)) {
    return '—';
  }
  return new Intl.NumberFormat(locale).format(Math.round(value));
}

/**
 * Format tỉ lệ [0..1] thành phần trăm.
 * 0.992 → "99.20%" (mặc định 2 chữ số thập phân)
 */
export function formatPercent(value: number | null | undefined, decimals = 2): string {
  if (value === null || value === undefined || !Number.isFinite(value)) {
    return '—';
  }
  return `${(value * 100).toFixed(decimals)}%`;
}

/**
 * Format duration ms thành chuỗi ngắn gọn.
 * 1250 → "1.25s"
 * 320 → "320ms"
 * 65432 → "65.4s"
 */
export function formatDurationMs(value: number | null | undefined): string {
  if (value === null || value === undefined || !Number.isFinite(value)) {
    return '—';
  }
  if (value < 1000) {
    return `${Math.round(value)}ms`;
  }
  const seconds = value / 1000;
  if (seconds < 60) {
    return `${seconds.toFixed(seconds < 10 ? 2 : 1)}s`;
  }
  const minutes = seconds / 60;
  return `${minutes.toFixed(1)}m`;
}

export type DeltaDirection = 'up' | 'down' | 'flat' | 'unknown';

export interface DeltaDisplay {
  readonly direction: DeltaDirection;
  readonly text: string;
  /** true nếu delta theo hướng "tốt lên" (tùy metric — ví dụ p95 tăng là xấu). */
  readonly positive: boolean;
}

/**
 * Format delta % cho KPI badge.
 * - delta null → direction 'unknown', text '—'
 * - delta > 0.5 → 'up'
 * - delta < -0.5 → 'down'
 * - còn lại → 'flat'
 *
 * @param lowerIsBetter true với các metric như latency (p95 giảm là tốt)
 */
export function formatDelta(deltaPct: number | null | undefined, lowerIsBetter = false): DeltaDisplay {
  if (deltaPct === null || deltaPct === undefined || !Number.isFinite(deltaPct)) {
    return { direction: 'unknown', text: '—', positive: false };
  }

  const abs = Math.abs(deltaPct);
  const direction: DeltaDirection = abs < 0.5 ? 'flat' : deltaPct > 0 ? 'up' : 'down';

  const sign = deltaPct > 0 ? '+' : '';
  const text = direction === 'flat' ? '0%' : `${sign}${deltaPct.toFixed(1)}%`;

  const positive = direction === 'flat' ? true : lowerIsBetter ? direction === 'down' : direction === 'up';

  return { direction, text, positive };
}

/**
 * Format nhãn trục X cho chart theo granularity.
 * - hour : "14:00 08/10" (giờ + ngày/tháng)
 * - day  : "08/10"
 * - week : "Tuần 08/10"
 * - month: "10/2026"
 */
export function formatBucketLabel(
  bucketIso: string,
  dateIso: string,
  granularity: 'hour' | 'day' | 'week' | 'month',
  locale = 'vi-VN',
): string {
  const bucketMs = Date.parse(bucketIso);
  const dateMs = Date.parse(dateIso);

  if (granularity === 'hour' && Number.isFinite(bucketMs)) {
    const d = new Date(bucketMs);
    const hh = String(d.getHours()).padStart(2, '0');
    const mm = String(d.getMinutes()).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    const mo = String(d.getMonth() + 1).padStart(2, '0');
    return `${hh}:${mm} ${dd}/${mo}`;
  }

  if (!Number.isFinite(dateMs)) {
    return dateIso;
  }
  const d = new Date(dateMs);

  if (granularity === 'month') {
    return `${String(d.getMonth() + 1).padStart(2, '0')}/${d.getFullYear()}`;
  }

  if (granularity === 'week') {
    const dd = String(d.getDate()).padStart(2, '0');
    const mo = String(d.getMonth() + 1).padStart(2, '0');
    return `Tuần ${dd}/${mo}`;
  }

  // day (default)
  const dd = String(d.getDate()).padStart(2, '0');
  const mo = String(d.getMonth() + 1).padStart(2, '0');
  return `${dd}/${mo}`;
}
