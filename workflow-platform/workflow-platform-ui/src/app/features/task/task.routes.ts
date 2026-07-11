import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('../task/task-list/component/task-list.component').then(m => m.TaskList)
  }
];