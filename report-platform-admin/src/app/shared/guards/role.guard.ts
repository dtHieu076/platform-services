import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';

export const roleGuard = (requiredRole: 'SUPER_ADMIN' | 'OPERATOR'): CanActivateFn => {
  return () => {
    const authService = inject(AuthService);
    const router = inject(Router);

    // PURPOSE: Restrict sensitive admin actions based on role hierarchy
    if (authService.hasRole(requiredRole)) {
      return true;
    }

    router.navigate(['/dashboard']);
    return false;
  };
};
