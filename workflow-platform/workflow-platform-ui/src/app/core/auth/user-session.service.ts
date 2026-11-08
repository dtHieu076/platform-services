import { Injectable, computed, signal } from '@angular/core';
import { AvailableOrganization, SessionSnapshot, SessionUser } from './session-user.model';

const AUTH_FLAG_KEY = 'nexura.auth';

@Injectable({
  providedIn: 'root',
})
export class UserSessionService {
  private readonly accessTokenState = signal<string | null>(null);
  private readonly accessTokenExpiresAtState = signal<string | null>(null);
  private readonly currentUserState = signal<SessionUser | null>(null);
  private readonly availableOrganizationsState = signal<readonly AvailableOrganization[]>([]);
  private readonly defaultEnvironmentNameState = signal<string | null>(null);

  readonly accessToken = this.accessTokenState.asReadonly();
  readonly accessTokenExpiresAt = this.accessTokenExpiresAtState.asReadonly();
  readonly currentUser = this.currentUserState.asReadonly();
  readonly availableOrganizations = this.availableOrganizationsState.asReadonly();

  readonly currentOrganizationId = computed(() => this.currentUserState()?.organizationId ?? null);

  readonly authenticated = computed(() => this.currentUserState() !== null && this.isAccessTokenValid());

  saveSession(snapshot: SessionSnapshot): void {
    this.accessTokenState.set(snapshot.accessToken);
    this.accessTokenExpiresAtState.set(snapshot.accessTokenExpiresAt);
    this.currentUserState.set(snapshot.currentUser);
    this.availableOrganizationsState.set(snapshot.availableOrganizations);
    this.defaultEnvironmentNameState.set(snapshot.defaultEnvironmentName ?? null);

    // [SPLASH] Đánh dấu user đã auth thật → F5 sau này skip splash.
    try {
      localStorage.setItem(AUTH_FLAG_KEY, '1');
    } catch {
      /* private mode / quota — bỏ qua */
    }
  }

  clear(): void {
    this.accessTokenState.set(null);
    this.accessTokenExpiresAtState.set(null);
    this.currentUserState.set(null);
    this.availableOrganizationsState.set([]);
    this.defaultEnvironmentNameState.set(null);

    // [SPLASH] Xoá flag → lần F5 tiếp theo splash sẽ hiện lại.
    try {
      localStorage.removeItem(AUTH_FLAG_KEY);
    } catch {
      /* bỏ qua */
    }
  }

  readAccessToken(): string | null {
    return this.accessTokenState();
  }

  readAccessTokenExpiresAt(): string | null {
    return this.accessTokenExpiresAtState();
  }

  readCurrentUser(): SessionUser | null {
    return this.currentUserState();
  }

  snapshot(): SessionSnapshot | null {
    const accessToken = this.accessTokenState();
    const accessTokenExpiresAt = this.accessTokenExpiresAtState();
    const currentUser = this.currentUserState();

    if (!accessToken || !accessTokenExpiresAt || !currentUser) {
      return null;
    }

    return {
      accessToken,
      accessTokenExpiresAt,
      currentUser,
      availableOrganizations: this.availableOrganizationsState(),
      defaultEnvironmentName: this.defaultEnvironmentNameState() ?? undefined,
    };
  }

  isAccessTokenValid(clockSkewSeconds = 15): boolean {
    const accessToken = this.accessTokenState();
    const expiresAt = this.accessTokenExpiresAtState();

    if (!accessToken || !expiresAt) return false;

    const expiresAtMilliseconds = Date.parse(expiresAt);
    if (!Number.isFinite(expiresAtMilliseconds)) return false;

    const clockSkewMilliseconds = clockSkewSeconds * 1000;
    return Date.now() + clockSkewMilliseconds < expiresAtMilliseconds;
  }

  static hasPersistedAuth(): boolean {
    try {
      return localStorage.getItem(AUTH_FLAG_KEY) === '1';
    } catch {
      return false;
    }
  }
}
