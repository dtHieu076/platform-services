/**
 * DTO cho một phần tử trong danh sách credential của Service.
 * Nguồn sự thật: ServiceCredentialView.java (backend, list credentials).
 *
 * Khác với CredentialResponse (issue response):
 *  - Không bao giờ chứa secret.
 *  - Có trạng thái revoked.
 *  - Không có credentialType hay warning.
 */
export interface ServiceCredentialListItemResponse {
  readonly id: string;
  readonly serviceId: string;
  readonly label: string | null;
  readonly apiKeyPrefix: string;
  readonly issuedAt: string;
  readonly expiresAt: string | null;
  readonly revokedAt: string | null;
  readonly issuedBy: string | null;
  /** Thời điểm credential được dùng gần nhất. */
  readonly lastUsedAt: string | null;

  /** Số lần credential được dùng trong 24h qua. */
  readonly useCount24h: number;
}
