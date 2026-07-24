import { Injectable, signal } from '@angular/core';
import { AdminUser } from '../types/auth.model';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  private readonly APP_VERSION = 'v1';
  private readonly TOKEN_KEY = `admin_jwt_token_${this.APP_VERSION}`;
  private readonly USER_KEY = `admin_user_${this.APP_VERSION}`;

  currentUser = signal<AdminUser | null>(this.getStoredUser());


  // PURPOSE: Check if token exists
  isLoggedIn(): boolean {
    const token = this.getStoredToken();
    if (!token) return false;

    // Nguyên tắc 2: Kiểm tra cấu trúc định dạng của JWT (gồm 3 phần cách nhau bởi dấu chấm)
    const parts = token.split('.');
    if (parts.length !== 3) {
      console.warn('Phát hiện cấu trúc Token không đúng định dạng JWT. Tiến hành dọn dẹp Session.');
      this.clearSession();
      return false;
    }

    // Nguyên tắc 2: Chủ động giải mã và kiểm tra thời hạn hết hạn (exp) của Token ngay tại Frontend
    try {
      const payload = JSON.parse(atob(parts[1])); // Giải mã Base64 phần Payload của JWT
      if (payload.exp && Date.now() >= payload.exp * 1000) {
        console.warn('Token đã hết hạn sử dụng. Tiến hành dọn dẹp Session.');
        this.clearSession();
        return false;
      }
    } catch (e) {
      console.error('Lỗi giải mã thông tin Token, dọn dẹp rác dữ liệu:', e);
      this.clearSession();
      return false;
    }

    return true;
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
    // Nguyên tắc 1: Bao bọc bằng try-catch để tránh việc dữ liệu JSON rác làm sập ứng dụng lúc khởi động
    try {
      const data = localStorage.getItem(this.USER_KEY);
      return data ? JSON.parse(data) : null;
    } catch (e) {
      console.error('Lỗi phân tích dữ liệu User trong Storage, thực hiện dọn dẹp bộ nhớ:', e);
      this.clearSession();
      return null;
    }
  }
}
