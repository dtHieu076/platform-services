import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { Store } from '@ngrx/store';
import { map } from 'rxjs';

import { AuthActions } from '../../features/audit/auth/store/auth.action';
import { AuthNavigationService } from './auth-navigation.service';
import { AuthSessionCoordinatorService } from './auth-session-coordinator.service';
import { UserSessionService } from './user-session.service';

/**
 * Guard bảo vệ các route yêu cầu xác thực.
 *
 * Kiểm tra Access Token hiện tại, nếu không hợp lệ sẽ gọi coordinator
 * để phục hồi phiên (refresh token) trước khi quyết định cho phép truy cập.
 */
export const authGuard: CanActivateFn = (_route, state) => {
  const session = inject(UserSessionService);
  const coordinator = inject(AuthSessionCoordinatorService);
  const navigation = inject(AuthNavigationService);
  const store = inject(Store);

  if (session.isAccessTokenValid() && session.readCurrentUser()) {
    return true;
  }

  const alreadyAttempted = coordinator.hasAttemptedRestore();

  return coordinator.restoreSession().pipe(
    map((snapshot) => {
      if (!snapshot) {
        if (!alreadyAttempted) {
          store.dispatch(AuthActions.restoreSessionFailure({ error: null }));
        }
        return navigation.createLoginUrl(state.url);
      }

      store.dispatch(
        AuthActions.restoreSessionSuccess({
          currentUser: snapshot.currentUser,
          accessTokenExpiresAt: snapshot.accessTokenExpiresAt,
          availableOrganizations: snapshot.availableOrganizations,
        }),
      );

      return true;
    }),
  );
};
