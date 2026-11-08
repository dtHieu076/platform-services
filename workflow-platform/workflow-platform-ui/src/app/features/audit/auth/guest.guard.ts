import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { Store } from '@ngrx/store';
import { map } from 'rxjs';

import { AuthNavigationService } from '../../../core/auth/auth-navigation.service';
import { AuthSessionCoordinatorService } from '../../../core/auth/auth-session-coordinator.service';
import { UserSessionService } from '../../../core/auth/user-session.service';
import { AuthActions } from './store/auth.action';

/**
 * Guard cho các route dành cho khách (/login, /register).
 *
 * - Đã có phiên hợp lệ (trong bộ nhớ hoặc refresh cookie còn hạn) -> chuyển vào app.
 * - Không có phiên -> cho phép vào trang.
 */
export const guestGuard: CanActivateFn = (route) => {
  const session = inject(UserSessionService);
  const coordinator = inject(AuthSessionCoordinatorService);
  const navigation = inject(AuthNavigationService);
  const store = inject(Store);

  const returnUrl = route.queryParamMap.get('returnUrl');

  const inMemory = session.snapshot();
  if (inMemory && session.isAccessTokenValid()) {
    return navigation.createAuthenticatedUrl(inMemory, returnUrl);
  }

  const alreadyAttempted = coordinator.hasAttemptedRestore();

  return coordinator.restoreSession().pipe(
    map((snapshot) => {
      if (!snapshot) {
        if (!alreadyAttempted) {
          store.dispatch(AuthActions.restoreSessionFailure({ error: null }));
        }
        return true;
      }

      store.dispatch(
        AuthActions.restoreSessionSuccess({
          currentUser: snapshot.currentUser,
          accessTokenExpiresAt: snapshot.accessTokenExpiresAt,
          availableOrganizations: snapshot.availableOrganizations,
        }),
      );

      return navigation.createAuthenticatedUrl(snapshot, returnUrl);
    }),
  );
};
