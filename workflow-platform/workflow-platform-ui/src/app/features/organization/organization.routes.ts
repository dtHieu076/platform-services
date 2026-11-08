import { inject } from '@angular/core';
import { Routes } from '@angular/router';

import { UserSessionService } from '../../core/auth/user-session.service';

export const routes: Routes = [
  // 1) Route rỗng: chuyển hướng tới org hiện tại
  {
    path: '',
    pathMatch: 'full',
    redirectTo: () => {
      const orgId = inject(UserSessionService).currentOrganizationId();

      // Không có org → về dashboard
      if (!orgId) {
        return '/dashboard';
      }

      // Trả chuỗi KHÔNG có dấu "/" đầu → router hiểu là relative
      // → /organizations/{orgId}
      return orgId;
    },
  },

  // 2) Route có id cụ thể
  {
    path: ':id',
    data: {
      title: 'menu.organization.settings',
      icon: 'organizations',
    },
    loadComponent: () =>
      import('./pages/organization-settings/organization-settings.component').then(
        (m) => m.OrganizationSettingsComponent,
      ),
  },
];
