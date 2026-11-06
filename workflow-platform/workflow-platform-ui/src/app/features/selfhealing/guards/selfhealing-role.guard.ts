import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { UserSessionService } from '../../../core/auth/user-session.service';

export type SelfhealingRole = 'view' | 'approve' | 'catalog-admin' | 'system-admin';

const ROLE_HIERARCHY: Record<SelfhealingRole, readonly string[]> = {
  view: [
    'platform_admin',
    'operator',
    'viewer',
    'selfhealing_viewer',
    'selfhealing_approver',
    'selfhealing_catalog_admin',
    'selfhealing_system_admin',
  ],
  approve: [
    'platform_admin',
    'operator',
    'selfhealing_approver',
    'selfhealing_catalog_admin',
    'selfhealing_system_admin',
  ],
  'catalog-admin': ['platform_admin', 'selfhealing_catalog_admin', 'selfhealing_system_admin'],
  'system-admin': ['platform_admin', 'selfhealing_system_admin'],
};

export function hasSelfhealingRole(userRoles: readonly string[], required: SelfhealingRole): boolean {
  const allowed = ROLE_HIERARCHY[required];
  return userRoles.some((r) => allowed.includes(r));
}

export const selfhealingRoleGuard: CanActivateFn = (route) => {
  const session = inject(UserSessionService);
  const router = inject(Router);

  const required = (route.data['selfhealingRole'] as SelfhealingRole | undefined) ?? 'view';
  const user = session.readCurrentUser();

  if (!user) {
    return router.createUrlTree(['/login']);
  }

  return hasSelfhealingRole(user.roles, required) ? true : router.createUrlTree(['/403']);
};
