import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { guestGuard } from './features/audit/auth/guest.guard';
import { provideEffects } from '@ngrx/effects';
import { provideState } from '@ngrx/store';
import { TEAM_LIST_FEATURE_KEY, teamListReducer } from './features/user/team/store/team-list.reducer';
import { TeamListEffects } from './features/user/team/store/team-list.effect';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'dashboard',
    pathMatch: 'full',
  },

  // ── Auth (public / guest) ─────────────────────────────────
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/audit/auth/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/audit/auth/signup/signup.component').then((m) => m.SignupComponent),
  },
  {
    path: 'verify-email',
    loadComponent: () =>
      import('./features/audit/auth/verify-email/verify-email.component').then((m) => m.VerifyEmailComponent),
  },
  {
    path: 'accept-invitation',
    loadComponent: () =>
      import('./features/audit/auth/accept-invitation/accept-invitation.component').then(
        (m) => m.AcceptInvitationComponent,
      ),
  },
  {
    path: 'change-password',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/audit/auth/change-password-required/change-password-required.component').then(
        (m) => m.ChangePasswordRequiredComponent,
      ),
  },

  // ── Organization settings ─────────────────────────────────
  {
    path: 'organizations',
    canActivate: [authGuard],
    data: {
      title: 'menu.organization.settings',
      icon: 'organizations',
    },
    loadChildren: () => import('./features/organization/organization.routes').then((m) => m.routes),
  },

  // ── App features (layout) ────────────────────────────────
  {
    path: 'dashboard',
    canActivate: [authGuard],
    data: { title: 'menu.dashboard', icon: 'dashboard' },
    loadChildren: () => import('./features/dashboard/dashboard.routes').then((m) => m.routes),
  },
  {
    path: 'process-definitions',
    canActivate: [authGuard],
    data: { title: 'menu.processDefinition.list', icon: 'processDefinitions' },
    loadChildren: () => import('./features/process-definition/process-definition.routes').then((m) => m.routes),
  },
  {
    path: 'process-instances',
    canActivate: [authGuard],
    data: { title: 'menu.processInstance.list', icon: 'processInstances' },
    loadChildren: () => import('./features/process-instance/process-instance.routes').then((m) => m.routes),
  },
  {
    path: 'tasks',
    canActivate: [authGuard],
    data: { title: 'menu.task.list', icon: 'tasks' },
    loadChildren: () => import('./features/task/task.routes').then((m) => m.routes),
  },
  {
    path: 'incidents',
    canActivate: [authGuard],
    data: { title: 'menu.incident.list', icon: 'incidents' },
    loadChildren: () => import('./features/incident/incident.routes').then((m) => m.routes),
  },
  {
    path: 'topics',
    canActivate: [authGuard],
    data: { title: 'menu.topic.list', icon: 'topics' },
    loadChildren: () => import('./features/topic/topic.routes').then((m) => m.routes),
  },
  {
    path: 'services',
    canActivate: [authGuard],
    data: { title: 'menu.service.list', icon: 'services' },
    loadChildren: () => import('./features/service/service.routes').then((m) => m.routes),
  },
  {
    path: 'users',
    canActivate: [authGuard],
    data: { title: 'menu.user.list', icon: 'users' },
    loadChildren: () => import('./features/user/user.routes').then((m) => m.routes),
  },
  {
    path: 'teams',
    canActivate: [authGuard],
    data: { title: 'menu.user.teamList', icon: 'users' },
    providers: [provideState(TEAM_LIST_FEATURE_KEY, teamListReducer), provideEffects(TeamListEffects)],
    loadComponent: () => import('./features/user/team/component/team-list.component').then((m) => m.TeamListComponent),
  },
  {
    path: 'reports',
    canActivate: [authGuard],
    data: { title: 'menu.report.list', icon: 'reports' },
    loadChildren: () => import('./features/report/report.routes').then((m) => m.routes),
  },
  {
    path: 'audit-logs',
    canActivate: [authGuard],
    data: { title: 'menu.audit.list', icon: 'auditLogs' },
    loadChildren: () => import('./features/audit/audit.routes').then((m) => m.routes),
  },
  {
    path: 'settings',
    canActivate: [authGuard],
    data: { title: 'menu.system.settings', icon: 'settings' },
    loadChildren: () => import('./features/system/system.routes').then((m) => m.routes),
  },
  {
    path: 'inbound-webhooks',
    canActivate: [authGuard],
    data: { title: 'menu.inboundWebhook.list', icon: 'webhook' },
    loadChildren: () => import('./features/inbound-webhook/inbound-webhook.routes').then((m) => m.routes),
  },
  {
    path: 'outbound-webhooks',
    canActivate: [authGuard],
    data: { title: 'menu.outboundWebhook.overview', icon: 'webhook' },
    loadChildren: () =>
      import('./features/outboundwebhook/outboundwebhook.routes').then((m) => m.OUTBOUND_WEBHOOK_ROUTES),
  },
  {
    path: 'selfhealing',
    canActivate: [authGuard],
    data: { title: 'menu.selfhealing.failures', icon: 'selfhealing' },
    loadChildren: () => import('./features/selfhealing/selfhealing.routes').then((m) => m.routes),
  },
  {
    path: '**',
    redirectTo: 'dashboard',
  },
];
