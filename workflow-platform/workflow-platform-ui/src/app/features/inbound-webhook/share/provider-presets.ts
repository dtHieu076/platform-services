/**
 * Single source of truth cho provider preset.
 *
 * Mỗi preset mô tả **cơ chế xác thực** (không mô tả ngành nghề), giúp tránh
 * ấn tượng "inbound webhook chỉ dùng cho thanh toán".
 */
export type ProviderCategory = 'preset' | 'generic';

export interface ProviderPreset {
  /** Canonical provider key khớp với backend registry. */
  readonly key: string;
  /** Tên hiển thị. */
  readonly title: string;
  /** Mô tả cơ chế ký — chỉ nói kỹ thuật, không nói ngành. */
  readonly schemeDescription: string;
  /** Header mặc định nhận signature. */
  readonly signatureHeader: string;
  /** Ví dụ các nguồn dùng được — nêu đa ngành, không chỉ payment. */
  readonly exampleSources: readonly string[];
  /** Đánh dấu khuyến nghị (dùng cho generic). */
  readonly recommended?: boolean;
  /** Nhóm hiển thị trong wizard. */
  readonly category: ProviderCategory;
}

export const PROVIDER_PRESETS: readonly ProviderPreset[] = [
  {
    key: 'payos',
    title: 'PayOS',
    schemeDescription: 'Canonical từ `data` object (sort key) → HMAC-SHA256',
    signatureHeader: 'x-payos-signature',
    exampleSources: ['PayOS'],
    category: 'preset',
  },
  {
    key: 'stripe',
    title: 'Stripe',
    schemeDescription: 'timestamp.payload → HMAC-SHA256',
    signatureHeader: 'Stripe-Signature',
    exampleSources: ['Stripe'],
    category: 'preset',
  },
  {
    key: 'generic',
    title: 'Generic HMAC-SHA256',
    schemeDescription: 'raw body → HMAC-SHA256',
    signatureHeader: 'x-webhook-signature',
    exampleSources: [
      'Shopee',
      'Lazada',
      'Tiki',
      'GitHub',
      'GitLab',
      'Slack',
      'Discord',
      'Zalo OA',
      'Momo',
      'VNPay',
      'Partner API',
      'IoT webhook',
    ],
    recommended: true,
    category: 'generic',
  },
];

export function findPreset(key: string | null | undefined): ProviderPreset | null {
  if (!key) return null;
  return PROVIDER_PRESETS.find((p) => p.key === key) ?? null;
}

export function providerLabel(key: string | null | undefined): string {
  if (!key) return '—';
  return findPreset(key)?.title ?? key;
}

export function providerSchemeDescription(key: string | null | undefined): string {
  return findPreset(key)?.schemeDescription ?? 'HMAC-SHA256 (custom header)';
}
