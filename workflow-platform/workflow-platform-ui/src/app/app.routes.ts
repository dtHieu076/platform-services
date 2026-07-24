import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
    {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
    },
    {
        path: 'login',
        loadComponent: () => import('./features/auth/login/login.component').then(m => m.LoginComponent)
    },
    {
        path: 'dashboard',
        canActivate: [authGuard],
        loadChildren: () => import('./features/dashboard/dashboard.routes').then(m => m.routes)
    },
    {
        path: 'process-definitions',
        canActivate: [authGuard],
        loadChildren: () => import('./features/process-definition/process-definition.routes').then(m => m.routes)
    },
    {
        path: 'process-instances',
        canActivate: [authGuard],
        loadChildren: () => import('./features/process-instance/process-instance.routes').then(m => m.routes)
    },
    {
        path: 'tasks',
        canActivate: [authGuard],
        loadChildren: () => import('./features/task/task.routes').then(m => m.routes)
    },
    {
        path: 'incidents',
        canActivate: [authGuard],
        loadChildren: () => import('./features/incident/incident.routes').then(m => m.routes)
    },
    {
        path: 'topics',
        canActivate: [authGuard],
        loadChildren: () => import('./features/topic/topic.routes').then(m => m.routes)
    },
    {
        path: 'services',
        canActivate: [authGuard],
        loadChildren: () => import('./features/service/service.routes').then(m => m.routes)
    },
    {
        path: 'users',
        canActivate: [authGuard],
        loadChildren: () => import('./features/user/user.routes').then(m => m.routes)
    },
    {
        path: 'reports',
        canActivate: [authGuard],
        loadChildren: () => import('./features/report/report.routes').then(m => m.routes)
    },
    {
        path: 'audit-logs',
        canActivate: [authGuard],
        loadChildren: () => import('./features/audit/audit.routes').then(m => m.routes)
    },
    {
        path: 'settings',
        canActivate: [authGuard],
        loadChildren: () => import('./features/system/system.routes').then(m => m.routes)
    },
    {
        path: '**',
        redirectTo: 'dashboard'
    }
];