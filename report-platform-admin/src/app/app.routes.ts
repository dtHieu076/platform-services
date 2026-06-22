import { Routes } from '@angular/router';
import { authGuard } from './shared/guards/auth.guard';
import { roleGuard } from './shared/guards/role.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadChildren: () => import('./auth/auth.routes').then(m => m.authRoutes)
  },
  {
    path: 'dashboard',
    loadChildren: () => import('./dashboard/dashboard.routes').then(m => m.dashboardRoutes),
    canActivate: [authGuard]
  },
  {
    path: 'tenants',
    loadChildren: () => import('./tenants/tenants.routes').then(m => m.tenantsRoutes),
    canActivate: [authGuard]
  },
  {
    path: 'providers',
    loadChildren: () => import('./providers/providers.routes').then(m => m.providersRoutes),
    canActivate: [authGuard]
  },
  {
    path: 'consumers',
    loadChildren: () => import('./consumers/consumers.routes').then(m => m.consumersRoutes),
    canActivate: [authGuard]
  },
  {
    path: 'templates',
    loadChildren: () => import('./templates/templates.routes').then(m => m.templatesRoutes),
    canActivate: [authGuard]
  },
  {
    path: 'report-definitions',
    loadChildren: () => import('./report-definitions/report-definitions.routes').then(m => m.reportDefinitionsRoutes),
    canActivate: [authGuard]
  },
  {
    path: 'jobs',
    loadChildren: () => import('./jobs/jobs.routes').then(m => m.jobsRoutes),
    canActivate: [authGuard]
  },
  {
    path: 'dead-letters',
    loadChildren: () => import('./dead-letters/dead-letters.routes').then(m => m.deadLettersRoutes),
    canActivate: [authGuard]
  },
  {
    path: 'share-permissions',
    loadChildren: () => import('./share-permissions/share-permissions.routes').then(m => m.sharePermissionsRoutes),
    canActivate: [authGuard, roleGuard('SUPER_ADMIN')]
  },
  {
    path: 'audit-logs',
    loadChildren: () => import('./audit-logs/audit-logs.routes').then(m => m.auditLogsRoutes),
    canActivate: [authGuard]
  },
  {
    path: '',
    redirectTo: 'dashboard',
    pathMatch: 'full'
  }
];
