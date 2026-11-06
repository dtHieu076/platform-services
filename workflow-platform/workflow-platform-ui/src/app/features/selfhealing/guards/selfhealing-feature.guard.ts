import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { DEFAULT_FEATURE_FLAGS, FEATURE_FLAGS } from '../../../core/feature-flags/feature-flag.token';

export const selfhealingFeatureGuard: CanActivateFn = () => {
  const flags = inject(FEATURE_FLAGS, { optional: true }) ?? DEFAULT_FEATURE_FLAGS;
  const router = inject(Router);

  if (!flags.selfhealingEnabled) {
    return router.createUrlTree(['/dashboard']);
  }

  return true;
};
