import { Injectable, inject } from "@angular/core";
import { AuthService, LoginRequest, SsoConfigRequest } from "../../../core/api";

@Injectable({ providedIn: "root" })
export class AuthFacade {
  private readonly api = inject(AuthService);

  // Auth
  login(request: LoginRequest) { return this.api.authLogin(request); }

  // US-052: configure SSO provider
  configureSso(request: SsoConfigRequest) { return this.api.authConfigureSso(request); }

  // US-052: test SSO connectivity before activating
  testSsoConnection(request: SsoConfigRequest) { return this.api.authTestSsoConnection(request); }

  // TODO backend: GET /users/me - profile (currently decoding JWT locally - not optimal)
  // TODO backend: POST /auth/refresh - refresh JWT token
  // TODO backend: GET /auth/sso/authorize + /callback - SSO redirect flow
}