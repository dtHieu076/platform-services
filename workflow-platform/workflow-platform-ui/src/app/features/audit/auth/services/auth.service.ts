import { inject, Injectable } from '@angular/core';

import { TypedHttpClient } from '../../../../core/http/typed-http-client.service';
import { ApiResponse } from '../../../../share/contracts/http';
import {
  AuthenticationSessionResponse,
  LoginRequest,
  LogoutResponse,
  SsoConfigRequest,
  SsoTestConnectionResponse,
} from '../models';

@Injectable({
  providedIn: 'root',
})
export class AuthService {
  private readonly http = inject(TypedHttpClient);

  private readonly root = '/api/v1/auth';

  authLogin(
    request: LoginRequest,
  ) {
    return this.http.postJson<
      ApiResponse<AuthenticationSessionResponse>,
      LoginRequest
    >(
      `${this.root}/login`,
      request,
      {
        withCredentials: true,
      },
    );
  }

  authRefresh() {
    return this.http.postJson<
      ApiResponse<AuthenticationSessionResponse>,
      Record<string, never>
    >(
      `${this.root}/refresh`,
      {},
      {
        withCredentials: true,
      },
    );
  }

  authLogout() {
    return this.http.postJson<
      ApiResponse<LogoutResponse>,
      Record<string, never>
    >(
      `${this.root}/logout`,
      {},
      {
        withCredentials: true,
      },
    );
  }

  authConfigureSso(
    request: SsoConfigRequest,
    ..._: unknown[]
  ) {
    return this.http.postJson<
      ApiResponse<Record<string, unknown>>,
      SsoConfigRequest
    >(
      `${this.root}/sso/config`,
      request,
    );
  }

  authTestSsoConnection(
    request: SsoConfigRequest,
    ..._: unknown[]
  ) {
    return this.http.postJson<
      ApiResponse<SsoTestConnectionResponse>,
      SsoConfigRequest
    >(
      `${this.root}/sso/test-connection`,
      request,
    );
  }
}