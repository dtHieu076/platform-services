export interface RegisterUserRequest {
  email: string;
  password: string;
  displayName: string;
}

export interface RegisterUserResponse {
  userId: string;
  email: string;
  requiresVerification: boolean;
}

export interface VerifyEmailRequest {
  token: string;
}

export interface VerifyEmailResponse {
  userId: string;
  email: string;
  organizationId: string;
  environmentId: string;
}

export interface ResendVerificationRequest {
  email: string;
}

export interface InvitationPreviewResponse {
  organizationId: string;
  organizationName: string;
  email: string;
  role: string;
  inviterDisplayName: string;
  expiresAt: string;
  accountExists: boolean;
  hasLocalPassword: boolean;
}

export interface AcceptInvitationRequest {
  token: string;
  password?: string;
  displayName?: string;
}

export interface AcceptInvitationWithGoogleRequest {
  token: string;
  idToken: string;
}

export interface AcceptInvitationResponse {
  userId: string;
  email: string;
  organizationId: string;
  organizationMemberId: string;
  accountCreated: boolean;
}

export interface SwitchOrganizationRequest {
  organizationId: string;
}
