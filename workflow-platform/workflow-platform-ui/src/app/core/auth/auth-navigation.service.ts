import { Injectable, inject } from '@angular/core';
import { Router, UrlTree } from '@angular/router';
import { SessionSnapshot } from './session-user.model';

const DEFAULT_AUTHENTICATED_ROUTE = '/dashboard';
const PASSWORD_CHANGE_ROUTE = '/change-password';
const LOGIN_ROUTE = '/login';

/**
 * Quản lý điều hướng liên quan đến phiên xác thực (Auth Navigation).
 */
@Injectable({
  providedIn: 'root',
})
export class AuthNavigationService {
  private readonly router = inject(Router);

  /**
   * Điều hướng người dùng sau khi đăng nhập thành công theo thứ tự ưu tiên:
   * 1. Đổi mật khẩu bắt buộc
   * 2. returnUrl hợp lệ
   * 3. Dashboard mặc định
   */
  navigateAfterLogin(session: SessionSnapshot): Promise<boolean> {
    const target = this.resolvePostLoginTarget(session);
    return this.router.navigateByUrl(target);
  }

  /**
   * Chuyển hướng về trang đăng nhập khi chủ động Logout (không lưu returnUrl).
   */
  navigateToLogin(): Promise<boolean> {
    return this.router.navigateByUrl(LOGIN_ROUTE);
  }

  /**
   * Tạo UrlTree đến trang đăng nhập kèm returnUrl (dùng cho Auth Guard).
   */
  createLoginUrl(returnUrl: string): UrlTree {
    if (!this.isSafeReturnUrl(returnUrl)) {
      return this.router.createUrlTree([LOGIN_ROUTE]);
    }

    return this.router.createUrlTree([LOGIN_ROUTE], {
      queryParams: { returnUrl },
    });
  }

  /**
   * Tạo UrlTree đích khi người dùng ĐÃ có phiên hợp lệ mà vẫn vào trang guest (vd /login).
   * Thứ tự ưu tiên: đổi mật khẩu bắt buộc -> returnUrl hợp lệ -> dashboard.
   */
  createAuthenticatedUrl(session: SessionSnapshot, returnUrl: string | null): UrlTree {
    if (session.currentUser.mustChangePassword) {
      return this.router.createUrlTree([PASSWORD_CHANGE_ROUTE]);
    }

    if (this.isSafeReturnUrl(returnUrl)) {
      return this.router.parseUrl(returnUrl);
    }

    return this.router.createUrlTree([DEFAULT_AUTHENTICATED_ROUTE]);
  }

  /**
   * Xác định route đích sau khi đăng nhập.
   */
  private resolvePostLoginTarget(session: SessionSnapshot): string {
    if (session.currentUser.mustChangePassword) {
      return PASSWORD_CHANGE_ROUTE;
    }

    const returnUrl = this.readCurrentReturnUrl();

    if (this.isSafeReturnUrl(returnUrl)) {
      return returnUrl;
    }

    return DEFAULT_AUTHENTICATED_ROUTE;
  }

  /**
   * Trích xuất returnUrl từ queryParams của URL hiện tại.
   */
  private readCurrentReturnUrl(): string | null {
    const currentUrlTree = this.router.parseUrl(this.router.url);
    const value = currentUrlTree.queryParams['returnUrl'];

    return typeof value === 'string' ? value : null;
  }

  /**
   * Kiểm tra tính an toàn của returnUrl (chỉ chấp nhận đường dẫn nội bộ hợp lệ).
   */
  private isSafeReturnUrl(value: string | null | undefined): value is string {
    if (typeof value !== 'string') {
      return false;
    }

    const normalized = value.trim();

    if (
      normalized.length === 0 ||
      !normalized.startsWith('/') ||
      normalized.startsWith('//') ||
      normalized.includes('://') ||
      normalized.includes('\\')
    ) {
      return false;
    }

    try {
      const targetTree = this.router.parseUrl(normalized);
      const primaryOutlet = targetTree.root.children['primary'];
      const firstSegment = primaryOutlet?.segments[0]?.path?.toLowerCase() ?? '';

      if (firstSegment === 'login' || firstSegment === 'change-password') {
        return false;
      }

      return true;
    } catch {
      return false;
    }
  }
}
