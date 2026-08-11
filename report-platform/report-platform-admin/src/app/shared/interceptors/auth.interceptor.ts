import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const token = authService.getStoredToken();

  // Đính kèm Token và X-Tenant-Id mặc định vào Header cho các request admin
  if (token && req.url.includes('/api/v1/admin')) {
    req = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}`,
        // Bổ sung X-Tenant-Id mặc định nếu request chưa tự đính kèm header này
        ...(req.headers.has('X-Tenant-Id') ? {} : { 'X-Tenant-Id': '1dec3298-dcaf-4208-a4e6-6e3c73cac842' })
      }
    });
  }

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401) {
        authService.clearSession();
        router.navigate(['/login']);
      }
      return throwError(() => error);
    })
  );
};