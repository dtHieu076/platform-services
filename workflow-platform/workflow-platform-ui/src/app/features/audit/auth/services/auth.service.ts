import { inject, Injectable } from '@angular/core';

import { TypedHttpClient } from '../../../../core/http/typed-http-client.service';
import { ApiResponse } from '../../../../share/contracts/http';
import {
  AcceptInvitationRequest,
  AcceptInvitationResponse,
  AcceptInvitationWithGoogleRequest,
  AuthenticationSessionResponse,
  InvitationPreviewResponse,
  LoginRequest,
  LogoutResponse,
  RegisterUserRequest,
  RegisterUserResponse,
  ResendVerificationRequest,
  SsoConfigRequest,
  SsoTestConnectionResponse,
  SwitchOrganizationRequest,
  VerifyEmailRequest,
  VerifyEmailResponse,
} from '../models';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly http = inject(TypedHttpClient);
  private readonly root = '/api/v1/auth';

  authLogin(request: LoginRequest) {
    return this.http.postJson<ApiResponse<AuthenticationSessionResponse>, LoginRequest>(`${this.root}/login`, request, {
      withCredentials: true,
    });
  }

  authRefresh() {
    return this.http.postJson<ApiResponse<AuthenticationSessionResponse>, Record<string, never>>(
      `${this.root}/refresh`,
      {},
      { withCredentials: true },
    );
  }

  authLogout() {
    return this.http.postJson<ApiResponse<LogoutResponse>, Record<string, never>>(
      `${this.root}/logout`,
      {},
      { withCredentials: true },
    );
  }

  authSwitchOrganization(request: SwitchOrganizationRequest) {
    return this.http.postJson<ApiResponse<AuthenticationSessionResponse>, SwitchOrganizationRequest>(
      `${this.root}/switch-organization`,
      request,
      { withCredentials: true },
    );
  }

  authRegister(request: RegisterUserRequest) {
    return this.http.postJson<ApiResponse<RegisterUserResponse>, RegisterUserRequest>(`${this.root}/register`, request);
  }

  authVerifyEmail(request: VerifyEmailRequest) {
    return this.http.postJson<ApiResponse<VerifyEmailResponse>, VerifyEmailRequest>(
      `${this.root}/verify-email`,
      request,
    );
  }

  authResendVerification(request: ResendVerificationRequest) {
    return this.http.postJson<void, ResendVerificationRequest>(`${this.root}/resend-verification`, request);
  }

  authPreviewInvitation(token: string) {
    return this.http.getJson<ApiResponse<InvitationPreviewResponse>>(`${this.root}/invitations/preview`, {
      params: { token },
    });
  }

  authAcceptInvitation(request: AcceptInvitationRequest) {
    return this.http.postJson<ApiResponse<AcceptInvitationResponse>, AcceptInvitationRequest>(
      `${this.root}/accept-invitation`,
      request,
    );
  }

  authAcceptInvitationWithGoogle(request: AcceptInvitationWithGoogleRequest) {
    return this.http.postJson<ApiResponse<AuthenticationSessionResponse>, AcceptInvitationWithGoogleRequest>(
      `${this.root}/accept-invitation/google`,
      request,
      { withCredentials: true },
    );
  }

  authConfigureSso(request: SsoConfigRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<Record<string, unknown>>, SsoConfigRequest>(
      `${this.root}/sso/config`,
      request,
    );
  }

  authTestSsoConnection(request: SsoConfigRequest, ..._: unknown[]) {
    return this.http.postJson<ApiResponse<SsoTestConnectionResponse>, SsoConfigRequest>(
      `${this.root}/sso/test-connection`,
      request,
    );
  }

  authGoogleLogin(request: { idToken: string }) {
    return this.http.postJson<ApiResponse<AuthenticationSessionResponse>, { idToken: string }>(
      `${this.root}/google-login`,
      request,
      { withCredentials: true },
    );
  }
}
