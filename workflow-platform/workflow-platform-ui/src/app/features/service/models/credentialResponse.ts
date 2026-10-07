/**
 * DTO phản ánh contract cấp credential của Service vệ tinh (UC-SM-02, api_key).
 * Nguồn sự thật: CredentialCreatedResponse.java (backend).
 */
export interface CredentialResponse {
  readonly credentialId: string;
  readonly serviceId: string;
  readonly credentialType: string;
  readonly secret: string;
  readonly apiKeyPrefix: string;
  readonly issuedAt: string;
  readonly expiresAt: string | null;
  readonly credentialStatus: string;
  readonly serviceLifecycleStatus: string;
  readonly warning: string;
}
