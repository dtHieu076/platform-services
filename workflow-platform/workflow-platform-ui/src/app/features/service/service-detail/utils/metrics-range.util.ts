import { MetricsGranularityInput, MetricsPreset } from '../../models/metricsGranularity';

const MS_PER_DAY = 24 * 60 * 60 * 1000;

export interface ResolvedRange {
  readonly from: string; // ISO instant
  readonly to: string; // ISO instant
}

/**
 * Tính from/to từ preset. `to` luôn là "bây giờ" (hoặc cuối ngày hôm nay),
 * `from` lùi về quá khứ theo preset.
 *
 * Quy ước timezone: dùng UTC để khớp backend (LocalDate.ofInstant(..., UTC)).
 * FE hiển thị ngày theo UTC+local tùy nhu cầu — util này không phụ thuộc timezone.
 */
export function resolveRangeForPreset(preset: MetricsPreset, now: Date = new Date()): ResolvedRange {
  const to = now.toISOString();

  switch (preset) {
    case 'today': {
      const start = startOfUtcDay(now);
      return { from: start.toISOString(), to };
    }
    case '7d': {
      const start = startOfUtcDay(new Date(now.getTime() - 6 * MS_PER_DAY));
      return { from: start.toISOString(), to };
    }
    case '30d': {
      const start = startOfUtcDay(new Date(now.getTime() - 29 * MS_PER_DAY));
      return { from: start.toISOString(), to };
    }
    case '90d': {
      const start = startOfUtcDay(new Date(now.getTime() - 89 * MS_PER_DAY));
      return { from: start.toISOString(), to };
    }
    case 'ytd': {
      const start = new Date(Date.UTC(now.getUTCFullYear(), 0, 1, 0, 0, 0, 0));
      return { from: start.toISOString(), to };
    }
    case 'custom':
      // Custom range phải được cung cấp bởi caller — fallback về 7d nếu gọi nhầm.
      return resolveRangeForPreset('7d', now);
  }
}

function startOfUtcDay(d: Date): Date {
  return new Date(Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate(), 0, 0, 0, 0));
}

/**
 * Kiểm tra custom range hợp lệ.
 * - from < to
 * - độ dài ≤ 366 ngày (khớp backend MAX_RANGE)
 * - to không vượt quá "bây giờ" quá 5 phút (dung sai clock skew)
 */
export function validateCustomRange(from: string, to: string): string | null {
  if (!from || !to) {
    return 'Vui lòng chọn đủ ngày bắt đầu và kết thúc.';
  }
  const fromMs = Date.parse(from);
  const toMs = Date.parse(to);

  if (!Number.isFinite(fromMs) || !Number.isFinite(toMs)) {
    return 'Định dạng ngày không hợp lệ.';
  }
  if (fromMs >= toMs) {
    return 'Ngày bắt đầu phải trước ngày kết thúc.';
  }
  const lengthDays = (toMs - fromMs) / MS_PER_DAY;
  if (lengthDays > 366) {
    return 'Khoảng thời gian tối đa là 366 ngày.';
  }
  if (toMs > Date.now() + 5 * 60 * 1000) {
    return 'Ngày kết thúc không được ở tương lai.';
  }
  return null;
}

/**
 * Gợi ý granularity theo độ dài range (chỉ hiển thị tham khảo trên UI).
 * Backend vẫn tự quyết định nếu user để 'auto'.
 */
export function suggestGranularity(from: string, to: string): MetricsGranularityInput {
  const fromMs = Date.parse(from);
  const toMs = Date.parse(to);
  if (!Number.isFinite(fromMs) || !Number.isFinite(toMs)) {
    return 'auto';
  }
  const hours = (toMs - fromMs) / (60 * 60 * 1000);
  if (hours <= 48) return 'hour';
  const days = hours / 24;
  if (days <= 90) return 'day';
  if (days <= 365) return 'week';
  return 'month';
}

/**
 * Format range để hiển thị ngắn gọn trên header dashboard.
 * Ví dụ: "01/10 – 08/10/2026" hoặc "01/10/2026 – 31/12/2026".
 */
export function formatRangeLabel(from: string, to: string, locale: string = 'vi-VN'): string {
  const fromMs = Date.parse(from);
  const toMs = Date.parse(to);
  if (!Number.isFinite(fromMs) || !Number.isFinite(toMs)) {
    return '';
  }
  const f = new Date(fromMs);
  const t = new Date(toMs);
  const sameYear = f.getFullYear() === t.getFullYear();
  const df = new Intl.DateTimeFormat(locale, {
    day: '2-digit',
    month: '2-digit',
    year: sameYear ? undefined : 'numeric',
  });
  const dt = new Intl.DateTimeFormat(locale, {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  });
  return `${df.format(f)} – ${dt.format(t)}`;
}
