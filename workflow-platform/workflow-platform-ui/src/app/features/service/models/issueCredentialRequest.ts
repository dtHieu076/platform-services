/**
 * DTO request cấp credential cho Service vệ tinh (UC-SM-02, api_key).
 * Nguồn sự thật: GenerateServiceCredentialRequest.java (backend).
 */
export interface IssueCredentialRequest {
  /**
   * Nhãn tự do cho credential. Không chứa secret.
   */
  readonly label?: string;

  /**
   * Số ngày credential còn hiệu lực. Mặc định 90 khi không gửi.
   * Giá trị hợp lệ: 1 ≤ x ≤ 3650.
   */
  readonly expiresInDays?: number;

  /**
   * Nếu true, thu hồi toàn bộ credential active hiện tại của Service
   * trước khi cấp credential mới.
   */
  readonly revokeExisting?: boolean;
}
