import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const token = authService.getStoredToken();

  // Đính kèm Token vào Header cho các request admin
  if (token && req.url.includes('/api/v1/admin')) {
    req = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`
      }
    });
  }

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      // Nếu Backend trả về lỗi 401 Unauthorized (Token hết hạn hoặc không hợp lệ)
      if (error.status === 401) {
        authService.clearSession(); // Xóa token cũ trong localStorage
        router.navigate(['/login']); // Điều hướng bắt buộc về trang login
      }
      return throwError(() => error);
    })
  );
};