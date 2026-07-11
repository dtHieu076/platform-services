import { Injectable, signal } from "@angular/core";

const KEY = "active_env";

/**
 * Env hien tai (dev/staging/prod).
 * Moi Facade su dung env.current() de goi API can X-Environment header.
 */
@Injectable({ providedIn: "root" })
export class EnvContextService {
  private readonly _current = signal<string>(this.read());
  readonly current = this._current.asReadonly();

  set(env: string): void {
    localStorage.setItem(KEY, env);
    this._current.set(env);
  }

  private read(): string {
    try { return localStorage.getItem(KEY) || "dev"; } catch { return "dev"; }
  }
}