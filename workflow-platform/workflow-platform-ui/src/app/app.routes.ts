import { Routes } from '@angular/router';

export const routes: Routes = [
    {
        path: '',
        redirectTo: 'dashboard',
        pathMatch: 'full'
    },
    {
        path: 'dashboard',
        loadChildren: () => import('./features/dashboard/dashboard.routes').then(m => m.routes)
    },
    {
        path: 'process-definitions',
        loadChildren: () => import('./features/process-definition/process-definition.routes').then(m => m.routes)
    },
    {
        path: 'process-instances',
        loadChildren: () => import('./features/process-instance/process-instance.routes').then(m => m.routes)
    },
    {
        path: 'tasks',
        loadChildren: () => import('./features/task/task.routes').then(m => m.routes)
    },
    {
        path: 'incidents',
        loadChildren: () => import('./features/incident/incident.routes').then(m => m.routes)
    },
    {
        path: 'topics',
        loadChildren: () => import('./features/topic/topic.routes').then(m => m.routes)
    },
    {
        path: 'services',
        loadChildren: () => import('./features/service/service.routes').then(m => m.routes)
    },
    {
        path: 'users',
        loadChildren: () => import('./features/user/user.routes').then(m => m.routes)
    },
    {
        path: 'settings',
        loadChildren: () => import('./features/system/system.routes').then(m => m.routes)
    },
    {
        path: 'audit-logs',
        loadChildren: () => import('./features/audit/audit.routes').then(m => m.routes)
    },
    {
        path: 'reports',
        loadChildren: () => import('./features/report/report.routes').then(m => m.routes)
    },
    {
        path: '**',
        redirectTo: 'dashboard'
    }
];