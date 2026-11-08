import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { UserSessionService } from '../../../core/auth/user-session.service';

export const guestGuard: CanActivateFn = () => {
  const session = inject(UserSessionService);
  const router = inject(Router);

  if (session.isAccessTokenValid() && session.readCurrentUser()) {
    return router.createUrlTree(['/dashboard']);
  }
  return true;
};