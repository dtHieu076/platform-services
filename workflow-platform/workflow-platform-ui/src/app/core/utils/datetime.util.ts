/**
 * Convert giá trị datetime-local (YYYY-MM-DDTHH:mm hoặc YYYY-MM-DDTHH:mm:ss)
 * thành chuỗi ISO-8601 UTC để gửi backend.
 *
 * Quy tắc:
 * - Input null/undefined/blank  → trả về undefined (không gửi param lên BE).
 * - Input parse được            → trả về chuỗi ISO-8601 UTC (vd: 2026-01-01T05:00:00.000Z).
 * - Input không parse được      → trả về undefined (im lặng, đẩy trách nhiệm về BE).
 *
 * Việc chuyển đổi dựa trên timezone của browser (giờ địa phương người dùng
 * đã nhập trong datetime-local), KHÔNG dùng UTC trực tiếp để tránh lệch giờ.
 */
export function toUtcIsoOrUndefined(value: string | null | undefined): string | undefined {
  if (value === null || value === undefined) {
    return undefined;
  }

  const normalized = String(value).trim();
  if (normalized.length === 0) {
    return undefined;
  }

  const parsed = new Date(normalized);
  const epoch = parsed.getTime();
  if (!Number.isFinite(epoch)) {
    return undefined;
  }

  return parsed.toISOString();
}
