import { Injectable, signal } from '@angular/core';
import { AdminUser } from '../types/auth.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly TOKEN_KEY = 'admin_jwt_token';
  private readonly USER_KEY = 'admin_user';

  currentUser = signal<AdminUser | null>(this.getStoredUser());

  // PURPOSE: Check if token exists
  isLoggedIn(): boolean {
    return !!localStorage.getItem(this.TOKEN_KEY);
  }

  // PURPOSE: Resolve roles for guard checks
  hasRole(role: 'SUPER_ADMIN' | 'OPERATOR'): boolean {
    const user = this.currentUser();
    if (!user) return false;
    if (role === 'SUPER_ADMIN') {
      return user.role === 'SUPER_ADMIN';
    }
    return user.role === 'SUPER_ADMIN' || user.role === 'OPERATOR';
  }

  getStoredToken(): string | null {
    return localStorage.getItem(this.TOKEN_KEY);
  }

  saveSession(token: string, user: AdminUser): void {
    localStorage.setItem(this.TOKEN_KEY, token);
    localStorage.setItem(this.USER_KEY, JSON.stringify(user));
    this.currentUser.set(user);
  }

  clearSession(): void {
    localStorage.removeItem(this.TOKEN_KEY);
    localStorage.removeItem(this.USER_KEY);
    this.currentUser.set(null);
  }

  private getStoredUser(): AdminUser | null {
    const data = localStorage.getItem(this.USER_KEY);
    return data ? JSON.parse(data) : null;
  }
}
